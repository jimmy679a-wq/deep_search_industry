package com.deepresearch.common.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Robust JSON parser with 5-level fallback cascade for parsing LLM output.
 * LLMs frequently produce malformed JSON, so this class tries multiple
 * strategies before giving up.
 */
public final class JsonParser {

    private static final ObjectMapper objectMapper = new ObjectMapper();

    private static final Pattern CODE_FENCE_PATTERN =
            Pattern.compile("(?s)```(?:json)?\\s*\\n?(.*?)\\n?\\s*```");

    private static final Pattern TRAILING_COMMA_PATTERN =
            Pattern.compile(",\\s*([}\\]])");

    private static final Pattern UNQUOTED_KEY_PATTERN =
            Pattern.compile("(?<=[{,])\\s*(\\w+)\\s*:");

    private static final Pattern INVALID_ESCAPE_PATTERN =
            Pattern.compile("\\\\[^\\\\\"/bfnrtu]");

    private JsonParser() {
        // utility class
    }

    /**
     * Parse LLM response to extract a JsonNode, with multiple fallback strategies.
     *
     * <p>Strategies (in order):
     * <ol>
     *   <li>Direct parse</li>
     *   <li>Extract from markdown code fences ({@code ```json ... ```} or {@code ``` ... ```})</li>
     *   <li>Extract content between first {@code {} or {@code [} and last matching bracket</li>
     *   <li>Fix common JSON issues (trailing commas, single quotes, unquoted keys, invalid escapes)</li>
     *   <li>Return null — caller should handle gracefully</li>
     * </ol>
     *
     * @param response raw LLM response text
     * @return parsed JsonNode, or null if all strategies fail
     */
    public static JsonNode parseToJsonNode(String response) {
        if (response == null || response.isBlank()) {
            return null;
        }
        String jsonStr = extractJsonString(response);
        if (jsonStr == null) {
            return null;
        }
        try {
            return objectMapper.readTree(jsonStr);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    /**
     * Parse LLM response to a specific class type.
     *
     * @param response raw LLM response text
     * @param clazz    target type
     * @param <T>      target type
     * @return deserialized object, or null if parsing fails
     */
    public static <T> T parse(String response, Class<T> clazz) {
        if (response == null || response.isBlank()) {
            return null;
        }
        String jsonStr = extractJsonString(response);
        if (jsonStr == null) {
            return null;
        }
        try {
            return objectMapper.readValue(jsonStr, clazz);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    /**
     * Try to extract a valid JSON string from an LLM response using multiple strategies.
     *
     * @param response raw LLM response text
     * @return best-effort JSON string, or null if extraction fails
     */
    public static String extractJsonString(String response) {
        if (response == null || response.isBlank()) {
            return null;
        }

        // Strategy 1: direct parse — just trim and return
        String trimmed = response.trim();
        if (isValidJson(trimmed)) {
            return trimmed;
        }

        // Strategy 2: extract from markdown code fence
        String fenced = extractFromCodeFence(trimmed);
        if (fenced != null && isValidJson(fenced)) {
            return fenced;
        }

        // Strategy 3: bracket extraction — find first {/[ through last }/]
        String bracketed = extractByBrackets(trimmed);
        if (bracketed != null && isValidJson(bracketed)) {
            return bracketed;
        }

        // Strategy 4: fix common JSON issues on the best candidate we have
        String candidate = fenced != null ? fenced : (bracketed != null ? bracketed : trimmed);
        String fixed = fixCommonIssues(candidate);
        if (isValidJson(fixed)) {
            return fixed;
        }

        // Also try fixing the trimmed string directly
        String fixedRaw = fixCommonIssues(trimmed);
        if (isValidJson(fixedRaw)) {
            return fixedRaw;
        }

        // Strategy 5: not implemented — return null for caller to handle
        return null;
    }

    /**
     * Extract JSON from a markdown code fence.
     *
     * @return extracted content or null if no fence found
     */
    private static String extractFromCodeFence(String text) {
        Matcher matcher = CODE_FENCE_PATTERN.matcher(text);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return null;
    }

    /**
     * Extract JSON by finding the first opening bracket/brace and last matching close.
     */
    private static String extractByBrackets(String text) {
        int curlyStart = text.indexOf('{');
        int squareStart = text.indexOf('[');

        if (curlyStart == -1 && squareStart == -1) {
            return null;
        }

        if (curlyStart != -1 && (squareStart == -1 || curlyStart < squareStart)) {
            int lastCurly = text.lastIndexOf('}');
            if (lastCurly > curlyStart) {
                return text.substring(curlyStart, lastCurly + 1);
            }
        }

        if (squareStart != -1) {
            int lastSquare = text.lastIndexOf(']');
            if (lastSquare > squareStart) {
                return text.substring(squareStart, lastSquare + 1);
            }
        }

        return null;
    }

    /**
     * Attempt to fix common JSON malformations produced by LLMs.
     */
    private static String fixCommonIssues(String text) {
        String fixed = text;

        // Fix trailing commas before } or ]
        fixed = TRAILING_COMMA_PATTERN.matcher(fixed).replaceAll("$1");

        // Fix unquoted keys: {key: value} -> {"key": value}
        fixed = UNQUOTED_KEY_PATTERN.matcher(fixed).replaceAll("\"$1\":");

        // Fix invalid escape sequences (remove the backslash)
        fixed = INVALID_ESCAPE_PATTERN.matcher(fixed).replaceAll("");

        // Fix single-quoted strings to double-quoted strings.
        // We only replace single quotes that look like JSON string delimiters:
        // a single quote preceded by [{:, or whitespace (opening) and followed by
        // a matching single quote before a :, ]}, or whitespace (closing).
        // This is a heuristic — it may mangle apostrophes in content, but LLM
        // outputs that need fixing are usually structured data, not prose.
        fixed = convertSingleQuotes(fixed);

        return fixed;
    }

    /**
     * Convert single-quoted JSON strings to double-quoted ones.
     * Heuristic: replace '...' with "..." when the quotes appear in a
     * JSON-like context (after {: or before ,}])
     */
    private static String convertSingleQuotes(String text) {
        // Simple approach: replace ' with " and then fix any double-double quotes.
        // Only do this if the string contains no double quotes already (or very few),
        // meaning the LLM likely used single quotes throughout.
        long doubleQuoteCount = text.chars().filter(c -> c == '"').count();
        long singleQuoteCount = text.chars().filter(c -> c == '\'').count();

        // If there are no double quotes and there are single quotes, it's safe
        // to convert all single quotes to double quotes.
        if (doubleQuoteCount == 0 && singleQuoteCount > 0) {
            return text.replace('\'', '"');
        }

        return text;
    }

    /**
     * Check whether a string is valid JSON.
     */
    private static boolean isValidJson(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        try {
            objectMapper.readTree(text);
            return true;
        } catch (JsonProcessingException e) {
            return false;
        }
    }
}
