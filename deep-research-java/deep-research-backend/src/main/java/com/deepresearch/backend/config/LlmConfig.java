package com.deepresearch.backend.config;

import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.time.Duration;

@Configuration
public class LlmConfig {

    @Value("${deep-research.llm.api-key}")
    private String apiKey;

    @Value("${deep-research.llm.base-url}")
    private String baseUrl;

    @Value("${deep-research.llm.model}")
    private String model;

    @Value("${deep-research.llm.temperature:0.7}")
    private double temperature;

    @Bean
    public ChatLanguageModel chatLanguageModel() {
        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(model)
                .temperature(temperature)
                .timeout(Duration.ofSeconds(120))
                .build();
    }
}
