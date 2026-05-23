package com.deepresearch.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService {

    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    // In-memory cache as fallback
    private final Map<String, List<SearchResult>> memoryCache = new ConcurrentHashMap<>();

    private final StringRedisTemplate redisTemplate;

    @Value("${deep-research.search.bocha.api-key:}")
    private String bochaApiKey;

    @Value("${deep-research.search.bocha.base-url:https://api.bochaai.com/v1}")
    private String bochaBaseUrl;

    @Data
    public static class SearchResult {
        private String title;
        private String url;
        private String snippet;
        private String summary;
        private String siteName;
        private String date;

        public static SearchResult of(String title, String url, String snippet, String summary, String siteName, String date) {
            SearchResult r = new SearchResult();
            r.setTitle(title);
            r.setUrl(url);
            r.setSnippet(snippet);
            r.setSummary(summary);
            r.setSiteName(siteName);
            r.setDate(date);
            return r;
        }
    }

    public List<SearchResult> search(String query) {
        return search(query, 10);
    }

    public List<SearchResult> search(String query, int count) {
        // Check cache
        String cacheKey = "search_cache:" + query.hashCode();
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null) {
                return objectMapper.readValue(cached,
                        objectMapper.getTypeFactory().constructCollectionType(List.class, SearchResult.class));
            }
        } catch (Exception e) {
            log.debug("Redis cache read failed, checking memory cache");
        }

        List<SearchResult> memoryCached = memoryCache.get(cacheKey);
        if (memoryCached != null) {
            return memoryCached;
        }

        // Execute search
        List<SearchResult> results = executeBochaSearch(query, count);

        // Cache results
        if (!results.isEmpty()) {
            memoryCache.put(cacheKey, results);
            try {
                String json = objectMapper.writeValueAsString(results);
                redisTemplate.opsForValue().set(cacheKey, json, 1, TimeUnit.HOURS);
            } catch (Exception e) {
                log.warn("Failed to cache search results in Redis");
            }
        }

        return results;
    }

    private List<SearchResult> executeBochaSearch(String query, int count) {
        if (bochaApiKey == null || bochaApiKey.isBlank()) {
            log.warn("Bocha API key not configured, returning empty results");
            return Collections.emptyList();
        }

        try {
            String requestBody = objectMapper.writeValueAsString(Map.of(
                    "query", query,
                    "count", count,
                    "summary", true
            ));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(bochaBaseUrl + "/web-search"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + bochaApiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .timeout(Duration.ofSeconds(30))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                log.error("Bocha search failed with status {}: {}", response.statusCode(), response.body());
                return Collections.emptyList();
            }

            return parseBochaResponse(response.body());
        } catch (Exception e) {
            log.error("Bocha search failed for query [{}]: {}", query, e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<SearchResult> parseBochaResponse(String responseBody) {
        List<SearchResult> results = new ArrayList<>();
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode webPages = root.path("data").path("webPages").path("value");
            if (webPages.isArray()) {
                for (JsonNode page : webPages) {
                    results.add(SearchResult.of(
                            page.path("name").asText(""),
                            page.path("url").asText(""),
                            page.path("snippet").asText(""),
                            page.path("summary").asText(""),
                            page.path("siteName").asText(""),
                            page.path("datePublished").asText("")
                    ));
                }
            }
        } catch (Exception e) {
            log.error("Failed to parse Bocha response: {}", e.getMessage());
        }
        return results;
    }
}
