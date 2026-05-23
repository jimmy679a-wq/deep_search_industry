package com.deepresearch.backend.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.util.StreamUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
public final class PromptLoader {

    private static final Map<String, String> cache = new ConcurrentHashMap<>();

    private PromptLoader() {}

    /**
     * Load a prompt template from classpath and substitute variables.
     * @param templateName template file name (e.g., "architect_planning.txt")
     * @param variables key-value pairs to substitute {key} placeholders
     * @return the resolved prompt string
     */
    public static String load(String templateName, Map<String, String> variables) {
        String template = cache.computeIfAbsent(templateName, name -> {
            try {
                var resource = new ClassPathResource("prompts/" + name);
                return StreamUtils.copyToString(resource.getInputStream(), StandardCharsets.UTF_8);
            } catch (IOException e) {
                log.error("Failed to load prompt template: {}", name, e);
                throw new RuntimeException("Prompt template not found: " + name, e);
            }
        });

        String result = template;
        for (Map.Entry<String, String> entry : variables.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", entry.getValue() != null ? entry.getValue() : "");
        }
        return result;
    }

    /**
     * Load a prompt template without variable substitution.
     */
    public static String load(String templateName) {
        return load(templateName, Map.of());
    }
}
