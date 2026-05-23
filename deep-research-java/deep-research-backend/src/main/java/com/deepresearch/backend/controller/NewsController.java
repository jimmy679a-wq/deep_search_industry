package com.deepresearch.backend.controller;

import com.deepresearch.backend.service.NewsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/news")
@RequiredArgsConstructor
public class NewsController {

    private final NewsService newsService;

    @GetMapping("/list")
    public Mono<ResponseEntity<?>> list(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(defaultValue = "10") int count) {
        String effectiveKeyword = keyword.isBlank() ? "金融 行业 最新" : keyword;
        return Mono.fromCallable(() -> {
            try {
                List<Map<String, Object>> news = newsService.searchNews(effectiveKeyword, count);
                return ResponseEntity.ok(Map.of("news", news, "count", news.size()));
            } catch (Exception e) {
                log.error("News search failed: {}", e.getMessage());
                return ResponseEntity.internalServerError().body(Map.<String, Object>of("error", e.getMessage()));
            }
        });
    }

    @GetMapping("/detail")
    public Mono<ResponseEntity<?>> detail(@RequestParam String url) {
        return Mono.fromCallable(() -> {
            try {
                return ResponseEntity.ok(newsService.getNewsDetail(url));
            } catch (Exception e) {
                log.error("News detail failed: {}", e.getMessage());
                return ResponseEntity.internalServerError().body(Map.<String, Object>of("error", e.getMessage()));
            }
        });
    }
}
