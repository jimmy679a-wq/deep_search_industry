package com.deepresearch.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class NewsService {

    private final SearchService searchService;

    public List<Map<String, Object>> searchNews(String keyword, int count) {
        List<SearchService.SearchResult> results = searchService.search(keyword + " 新闻", count);
        List<Map<String, Object>> news = new ArrayList<>();
        int i = 0;
        for (SearchService.SearchResult r : results) {
            news.add(Map.<String, Object>of(
                    "id", ++i,
                    "title", r.getTitle(),
                    "url", r.getUrl(),
                    "snippet", r.getSnippet(),
                    "summary", r.getSummary(),
                    "source", r.getSiteName(),
                    "date", r.getDate()));
        }
        return news;
    }

    public Map<String, Object> getNewsDetail(String url) {
        try {
            String title = searchService.search(url, 1).stream().findFirst()
                    .map(SearchService.SearchResult::getTitle).orElse("");
            return Map.of("url", url, "title", title);
        } catch (Exception e) {
            return Map.of("error", "获取新闻详情失败: " + e.getMessage());
        }
    }
}
