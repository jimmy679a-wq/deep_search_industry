package com.deepresearch.backend.service;

import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class LlmService {

    private final ChatLanguageModel chatLanguageModel;

    /**
     * Generate a response from the LLM.
     * @param prompt the prompt to send
     * @return the LLM response text
     */
    public String generate(String prompt) {
        return chatLanguageModel.chat(prompt);
    }

    /**
     * Generate with retry.
     */
    public String generate(String prompt, int maxRetries) {
        for (int i = 0; i < maxRetries; i++) {
            try {
                String response = chatLanguageModel.chat(prompt);
                if (response != null && !response.isBlank()) {
                    return response.trim();
                }
            } catch (Exception e) {
                log.warn("LLM generate failed on attempt {}/{}: {}", i + 1, maxRetries, e.getMessage());
                if (i == maxRetries - 1) throw e;
                try { Thread.sleep(1000L * (i + 1)); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); }
            }
        }
        throw new RuntimeException("LLM generate failed");
    }
}
