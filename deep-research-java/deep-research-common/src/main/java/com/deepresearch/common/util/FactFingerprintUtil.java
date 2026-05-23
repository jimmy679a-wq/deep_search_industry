package com.deepresearch.common.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility for computing semantic fact fingerprints used in deduplication.
 * Port of the Python {@code _compute_fact_fingerprint} function.
 *
 * <p>The fingerprint is derived from numbers and Chinese keywords found in
 * the fact content, then hashed to a compact hex string.
 */
public final class FactFingerprintUtil {

    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\d+\\.?\\d*");
    private static final Pattern CHINESE_KEYWORD_PATTERN = Pattern.compile("[\\u4e00-\\u9fa5]{2,4}");
    private static final int MAX_CHINESE_KEYWORDS = 5;

    private FactFingerprintUtil() {
        // utility class
    }

    /**
     * Compute a semantic fingerprint for fact deduplication.
     * Extracts numbers and Chinese keywords, combines them, and creates an MD5 hash.
     *
     * @param content the fact content text
     * @return 16-char hex fingerprint, or a 16-char zero string if content is null/blank
     */
    public static String computeFingerprint(String content) {
        if (content == null || content.isBlank()) {
            return "0000000000000000";
        }

        // 1. Extract numbers
        List<String> numbers = new ArrayList<>();
        Matcher numMatcher = NUMBER_PATTERN.matcher(content);
        while (numMatcher.find()) {
            numbers.add(numMatcher.group());
        }

        // 2. Extract Chinese keywords (2-4 characters), take first MAX_CHINESE_KEYWORDS
        List<String> keywords = new ArrayList<>();
        Matcher kwMatcher = CHINESE_KEYWORD_PATTERN.matcher(content);
        while (kwMatcher.find() && keywords.size() < MAX_CHINESE_KEYWORDS) {
            keywords.add(kwMatcher.group());
        }

        // 3. Combine: "num1,num2,num3|kw1,kw2,kw3"
        String combined = String.join(",", numbers) + "|" + String.join(",", keywords);

        // 4. MD5 hash, take first 16 chars
        return md5(combined).substring(0, 16);
    }

    /**
     * Compute MD5 hash of the given input string.
     *
     * @param input text to hash
     * @return 32-char lowercase hex digest
     */
    private static String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 computation failed", e);
        }
    }
}
