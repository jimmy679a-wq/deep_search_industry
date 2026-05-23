package com.deepresearch.backend.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class DatabaseService {

    private final JdbcTemplate jdbcTemplate;
    private final LlmService llmService;

    public List<String> listTables() {
        return jdbcTemplate.queryForList(
                "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_TYPE = 'BASE TABLE'",
                String.class);
    }

    public List<Map<String, Object>> getTableSchema(String tableName) {
        return jdbcTemplate.queryForList(
                "SELECT COLUMN_NAME as columnName, COLUMN_TYPE as columnType, IS_NULLABLE as isNullable, COLUMN_KEY as columnKey, COLUMN_COMMENT as columnComment FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? ORDER BY ORDINAL_POSITION",
                tableName);
    }

    public Map<String, Object> executeNaturalLanguage(String question) {
        // Build schema context
        StringBuilder schemaContext = new StringBuilder();
        List<String> tables = listTables();
        for (String table : tables) {
            schemaContext.append("Table: ").append(table).append("\n");
            List<Map<String, Object>> columns = getTableSchema(table);
            for (Map<String, Object> col : columns) {
                schemaContext.append("  ").append(col.get("columnName"))
                        .append(" ").append(col.get("columnType"));
                if (!"PRI".equals(col.get("columnKey"))) {
                    // skip
                } else {
                    schemaContext.append(" PRIMARY KEY");
                }
                String comment = (String) col.get("columnComment");
                if (comment != null && !comment.isBlank()) {
                    schemaContext.append(" -- ").append(comment);
                }
                schemaContext.append("\n");
            }
        }

        String prompt = String.format("""
                你是一个SQL专家。根据以下数据库Schema，将自然语言问题转换为MySQL查询语句。
                只返回SQL语句，不要任何解释。不要包含```sql```标记。

                数据库Schema:
                %s

                规则:
                1. 只生成SELECT查询语句
                2. 最多返回100条记录
                3. 使用标准MySQL语法

                问题: %s
                """, schemaContext, question);

        String sql;
        try {
            sql = llmService.generate(prompt).trim();
            // Clean up potential markdown wrapping
            if (sql.startsWith("```")) {
                sql = sql.replaceAll("```sql\\s*", "").replaceAll("```\\s*$", "").trim();
            }
        } catch (Exception e) {
            log.error("LLM SQL generation failed: {}", e.getMessage());
            return Map.of("error", "SQL生成失败: " + e.getMessage());
        }

        // Safety check: only allow SELECT
        String upperSql = sql.toUpperCase().trim();
        if (!upperSql.startsWith("SELECT")) {
            return Map.of("error", "只允许SELECT查询", "sql", sql);
        }
        // Block dangerous keywords
        if (upperSql.contains("DROP") || upperSql.contains("DELETE") || upperSql.contains("UPDATE")
                || upperSql.contains("INSERT") || upperSql.contains("ALTER") || upperSql.contains("TRUNCATE")) {
            return Map.of("error", "包含不允许的SQL操作", "sql", sql);
        }

        // Execute
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
            return Map.of("sql", sql, "rows", rows, "count", rows.size());
        } catch (Exception e) {
            log.error("SQL execution failed: {} | SQL: {}", e.getMessage(), sql);
            return Map.of("error", "SQL执行失败: " + e.getMessage(), "sql", sql);
        }
    }

    public Map<String, Object> executeSql(String sql) {
        String upperSql = sql.toUpperCase().trim();
        if (!upperSql.startsWith("SELECT")) {
            return Map.of("error", "只允许SELECT查询");
        }
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql);
            return Map.of("sql", sql, "rows", rows, "count", rows.size());
        } catch (Exception e) {
            return Map.of("error", "SQL执行失败: " + e.getMessage(), "sql", sql);
        }
    }
}
