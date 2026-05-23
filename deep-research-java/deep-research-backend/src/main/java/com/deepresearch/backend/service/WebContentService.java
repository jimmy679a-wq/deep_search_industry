package com.deepresearch.backend.service;

import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import java.util.Comparator;

@Slf4j
@Service
public class WebContentService {

    /**
     * Fetch and extract main content from a URL.
     * Extraction strategies: article tag -> largest text-density div -> body fallback.
     */
    public String extractContent(String url) {
        try {
            Document doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (compatible; DeepResearchBot/1.0)")
                    .timeout(10000)
                    .followRedirects(true)
                    .get();

            // Remove noise elements
            doc.select("script, style, nav, footer, header, aside, .ad, .sidebar, .navigation, .menu, .comment").remove();

            // Strategy 1: Try <article> tag
            Element article = doc.selectFirst("article");
            if (article != null && article.text().length() > 200) {
                return cleanText(article.text());
            }

            // Strategy 2: Find div with highest text density
            Elements divs = doc.select("div");
            Element bestDiv = divs.stream()
                    .filter(d -> d.text().length() > 200)
                    .max(Comparator.comparingInt(d -> d.text().length()))
                    .orElse(null);

            if (bestDiv != null) {
                return cleanText(bestDiv.text());
            }

            // Strategy 3: Body fallback
            Element body = doc.body();
            if (body != null) {
                return cleanText(body.text());
            }

            return "";
        } catch (Exception e) {
            log.error("Failed to extract content from URL [{}]: {}", url, e.getMessage());
            return "";
        }
    }

    /**
     * Fetch and return the document title.
     */
    public String extractTitle(String url) {
        try {
            Document doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (compatible; DeepResearchBot/1.0)")
                    .timeout(10000)
                    .followRedirects(true)
                    .get();
            return doc.title();
        } catch (Exception e) {
            return "";
        }
    }

    private String cleanText(String text) {
        if (text == null) return "";
        return text.replaceAll("\\s+", " ").trim();
    }
}
