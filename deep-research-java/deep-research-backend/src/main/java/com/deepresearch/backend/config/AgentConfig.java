package com.deepresearch.backend.config;

import com.deepresearch.backend.agent.*;
import com.deepresearch.backend.service.CodeExecutionService;
import com.deepresearch.backend.service.KnowledgeService;
import com.deepresearch.backend.service.SearchService;
import com.deepresearch.backend.service.WebContentService;
import dev.langchain4j.model.chat.ChatLanguageModel;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AgentConfig {

    @Bean
    public ChiefArchitect chiefArchitect(ChatLanguageModel chatModel) {
        return new ChiefArchitect(chatModel);
    }

    @Bean
    public DeepScout deepScout(ChatLanguageModel chatModel, SearchService searchService,
                               WebContentService webContentService, KnowledgeService knowledgeService) {
        return new DeepScout(chatModel, searchService, webContentService, knowledgeService);
    }

    @Bean
    public DataAnalyst dataAnalyst(ChatLanguageModel chatModel) {
        return new DataAnalyst(chatModel);
    }

    @Bean
    public CodeWizard codeWizard(ChatLanguageModel chatModel, CodeExecutionService codeExecutionService) {
        return new CodeWizard(chatModel, codeExecutionService);
    }

    @Bean
    public LeadWriter leadWriter(ChatLanguageModel chatModel) {
        return new LeadWriter(chatModel);
    }

    @Bean
    public CriticMaster criticMaster(ChatLanguageModel chatModel) {
        return new CriticMaster(chatModel);
    }
}
