package com.deepresearch.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * 文本向量化服务
 * <p>
 * 使用 Doubao/火山引擎 embedding API 生成向量
 * 若无 embedding API，回退到简单的 hash-based 向量
 */
@Slf4j
@Service
public class EmbeddingService {

    private static final ObjectMapper objectMapper = new ObjectMapper();
    private static final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    @Value("${deep-research.llm.api-key:}")
    private String apiKey;

    @Value("${deep-research.llm.base-url:}")
    private String baseUrl;

    @Value("${deep-research.embedding.model:doubao-embedding}")
    private String embeddingModel;

    @Value("${deep-research.embedding.dimension:768}")
    private int dimension;

    private volatile boolean apiAvailable = true;

    /**
     * 对单个文本生成向量
     */
    public List<Float> embed(String text) {
        if (text == null || text.isBlank()) return List.of();
        return embedBatch(List.of(text)).stream().findFirst().orElse(List.of());
    }

    /**
     * 批量生成向量
     */
    public List<List<Float>> embedBatch(List<String> texts) {
        if (texts.isEmpty()) return List.of();

        if (apiAvailable) {
            try {
                return callEmbeddingApi(texts);
            } catch (Exception e) {
                log.warn("Embedding API failed, falling back to hash vectors: {}", e.getMessage());
                apiAvailable = false;
            }
        }

        // Fallback: hash-based vectors (for development/testing)
        return texts.stream().map(this::hashEmbed).toList();
    }

    /**
     * 调用火山引擎 Embedding API
     */
    private List<List<Float>> callEmbeddingApi(List<String> texts) throws Exception {
        // 火山引擎 embedding 端点格式
        String url = baseUrl.replace("/chat/completions", "") + "/embeddings";

        String body = objectMapper.writeValueAsString(
                java.util.Map.of("model", embeddingModel, "input", texts));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                .timeout(Duration.ofSeconds(30))
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new RuntimeException("Embedding API returned " + response.statusCode());
        }

        JsonNode root = objectMapper.readTree(response.body());
        JsonNode dataArray = root.path("data");
        if (!dataArray.isArray()) {
            throw new RuntimeException("Invalid embedding response format");
        }

        List<List<Float>> embeddings = new ArrayList<>();
        for (JsonNode item : dataArray) {
            JsonNode vec = item.path("embedding");
            List<Float> vector = new ArrayList<>();
            if (vec.isArray()) {
                vec.forEach(v -> vector.add(v.floatValue()));
            }
            embeddings.add(vector);
        }
        return embeddings;
    }

    /**
     * 简单的 hash-based 向量（用于无 embedding API 时的回退方案）
     */
    private List<Float> hashEmbed(String text) {
        List<Float> vector = new ArrayList<>();
        for (int i = 0; i < dimension; i++) {
            vector.add(0.0f);
        }

        // Simple character-hash based embedding
        for (int i = 0; i < text.length(); i++) {
            int idx = Math.abs((text.charAt(i) * 31 + i) % dimension);
            vector.set(idx, vector.get(idx) + 1.0f);
        }

        // Normalize
        float norm = 0;
        for (float v : vector) norm += v * v;
        norm = (float) Math.sqrt(norm);
        if (norm > 0) {
            for (int i = 0; i < vector.size(); i++) {
                vector.set(i, vector.get(i) / norm);
            }
        }
        return vector;
    }
}
