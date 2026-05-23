package com.deepresearch.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Python代码执行沙箱服务
 * <p>
 * 开发环境: 本地Python进程执行（带资源限制）
 * 生产环境: Docker容器隔离执行
 */
@Slf4j
@Service
public class CodeExecutionService {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${deep-research.sandbox.python-path:python3}")
    private String pythonPath;

    @Value("${deep-research.sandbox.timeout-seconds:30}")
    private int timeoutSeconds;

    @Value("${deep-research.sandbox.use-docker:false}")
    private boolean useDocker;

    @Value("${deep-research.sandbox.docker-image:deepresearch/python-sandbox:latest}")
    private String dockerImage;

    /**
     * 在沙箱中执行Python代码，返回执行结果
     */
    public ExecutionResult execute(String code) {
        if (useDocker) {
            return executeInDocker(code);
        }
        return executeLocal(code);
    }

    /**
     * 本地执行（开发环境）
     */
    private ExecutionResult executeLocal(String code) {
        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("py_sandbox_");
            Path scriptFile = tempDir.resolve("script.py");
            Path chartFile = tempDir.resolve("chart.png");

            // 构建安全包装脚本
            String wrappedCode = buildSafeWrapper(code, chartFile.toString());
            Files.writeString(scriptFile, wrappedCode, StandardCharsets.UTF_8);

            ProcessBuilder pb = new ProcessBuilder(pythonPath, scriptFile.toString());
            pb.directory(tempDir.toFile());
            pb.redirectErrorStream(false);

            Process process = pb.start();

            // 读取stdout
            String stdout;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
                stdout = sb.toString().trim();
            }

            // 读取stderr
            String stderr;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getErrorStream(), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
                stderr = sb.toString().trim();
            }

            boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return ExecutionResult.error("代码执行超时（>" + timeoutSeconds + "秒）");
            }

            int exitCode = process.exitValue();
            String base64Chart = null;

            // 检查是否生成了图表
            if (Files.exists(chartFile) && Files.size(chartFile) > 0) {
                byte[] chartBytes = Files.readAllBytes(chartFile);
                base64Chart = Base64.getEncoder().encodeToString(chartBytes);
            }

            if (exitCode != 0) {
                return ExecutionResult.error(stderr.isBlank() ? "执行失败，退出码: " + exitCode : stderr);
            }

            return ExecutionResult.success(stdout, base64Chart);

        } catch (Exception e) {
            log.error("Python execution failed: {}", e.getMessage());
            return ExecutionResult.error("执行异常: " + e.getMessage());
        } finally {
            cleanupTempDir(tempDir);
        }
    }

    /**
     * Docker容器执行（生产环境）
     */
    private ExecutionResult executeInDocker(String code) {
        Path tempDir = null;
        try {
            tempDir = Files.createTempDirectory("py_sandbox_");
            Path scriptFile = tempDir.resolve("script.py");

            String wrappedCode = buildSafeWrapper(code, "/tmp/chart.png");
            Files.writeString(scriptFile, wrappedCode, StandardCharsets.UTF_8);

            ProcessBuilder pb = new ProcessBuilder(
                "docker", "run", "--rm",
                "--memory=256m",
                "--cpus=1",
                "--network=none",
                "-v", tempDir.toString() + ":/workspace:ro",
                "-v", tempDir.toString() + "/output:/output",
                dockerImage,
                "python", "/workspace/script.py"
            );
            pb.redirectErrorStream(false);

            Process process = pb.start();

            String stdout;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
                stdout = sb.toString().trim();
            }

            String stderr;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getErrorStream(), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line).append("\n");
                }
                stderr = sb.toString().trim();
            }

            boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return ExecutionResult.error("Docker执行超时");
            }

            int exitCode = process.exitValue();
            String base64Chart = null;

            Path outputChart = tempDir.resolve("output/chart.png");
            if (Files.exists(outputChart)) {
                byte[] chartBytes = Files.readAllBytes(outputChart);
                base64Chart = Base64.getEncoder().encodeToString(chartBytes);
            }

            if (exitCode != 0) {
                return ExecutionResult.error(stderr.isBlank() ? "执行失败，退出码: " + exitCode : stderr);
            }

            return ExecutionResult.success(stdout, base64Chart);

        } catch (Exception e) {
            log.error("Docker execution failed: {}", e.getMessage());
            return ExecutionResult.error("Docker执行异常: " + e.getMessage());
        } finally {
            cleanupTempDir(tempDir);
        }
    }

    /**
     * 构建安全包装脚本：限制import、预导入常用库、捕获输出
     */
    private String buildSafeWrapper(String userCode, String chartPath) {
        return """
            import sys, io, contextlib, base64, json
            import pandas as pd
            import numpy as np
            import matplotlib
            matplotlib.use('Agg')
            import matplotlib.pyplot as plt
            import seaborn as sns

            # 安全import白名单
            _ALLOWED_MODULES = {
                'pandas', 'numpy', 'matplotlib', 'seaborn',
                'datetime', 'math', 'statistics', 'json',
                'collections', 're', 'io'
            }
            _original_import = __builtins__.__import__
            def _safe_import(name, *args, **kwargs):
                base = name.split('.')[0]
                if base not in _ALLOWED_MODULES:
                    raise ImportError(f"模块 '{name}' 不允许导入")
                return _original_import(name, *args, **kwargs)
            __builtins__.__import__ = _safe_import

            # 禁用文件操作
            __builtins__.open = None

            # 中文字体配置
            plt.rcParams['font.sans-serif'] = ['SimHei', 'Arial Unicode MS', 'DejaVu Sans']
            plt.rcParams['axes.unicode_minus'] = False

            _stdout = io.StringIO()
            _stderr = io.StringIO()

            try:
                with contextlib.redirect_stdout(_stdout), contextlib.redirect_stderr(_stderr):
                    exec(%s)

                # 保存图表
                if plt.get_fignums():
                    plt.savefig('%s', dpi=200, bbox_inches='tight', facecolor='white')
                    plt.close('all')

                print("===STDOUT===")
                print(_stdout.getvalue())
                print("===STATUS===SUCCESS")

            except Exception as e:
                print("===STDOUT===")
                print(_stdout.getvalue())
                print("===STDERR===")
                print(_stderr.getvalue())
                print(f"===ERROR==={type(e).__name__}: {e}")
                print("===STATUS===FAILED")
            """.formatted(pythonStringLiteral(userCode), chartPath.replace("'", "\\'"));
    }

    private String pythonStringLiteral(String code) {
        // Use triple quotes to safely embed user code
        return "\"\"\"\n" + code.replace("\"\"\"", "\\\"\\\"\\\"") + "\n\"\"\"";
    }

    private void cleanupTempDir(Path tempDir) {
        if (tempDir == null) return;
        try {
            Files.walk(tempDir)
                .sorted((a, b) -> b.compareTo(a))
                .forEach(p -> {
                    try { Files.deleteIfExists(p); } catch (IOException ignored) {}
                });
        } catch (IOException ignored) {}
    }

    /**
     * 执行结果
     */
    public static class ExecutionResult {
        private boolean success;
        private String stdout;
        private String stderr;
        private String error;
        private String chartBase64;

        public static ExecutionResult success(String stdout, String chartBase64) {
            ExecutionResult r = new ExecutionResult();
            r.success = true;
            r.stdout = stdout;
            r.chartBase64 = chartBase64;
            return r;
        }

        public static ExecutionResult error(String error) {
            ExecutionResult r = new ExecutionResult();
            r.success = false;
            r.error = error;
            return r;
        }

        public boolean isSuccess() { return success; }
        public String getStdout() { return stdout; }
        public String getStderr() { return stderr; }
        public String getError() { return error; }
        public String getChartBase64() { return chartBase64; }
    }
}
