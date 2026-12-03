package com.echocache.echocache.llm;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

@Configuration
public class LlmConfig {

    @Bean
    @Order(1)
    @ConditionalOnExpression("!'${echocache.llm.api-key:}'.isEmpty()")
    LlmProvider primaryProvider(@Value("${echocache.llm.base-url}") String baseUrl,
                                @Value("${echocache.llm.api-key}") String apiKey,
                                @Value("${echocache.llm.model}") String model) {
        return new OpenAiCompatibleProvider("primary", baseUrl, apiKey, model);
    }

    @Bean
    @Order(2)
    @ConditionalOnExpression("!'${echocache.llm-backup.api-key:}'.isEmpty()")
    LlmProvider backupProvider(@Value("${echocache.llm-backup.base-url}") String baseUrl,
                               @Value("${echocache.llm-backup.api-key}") String apiKey,
                               @Value("${echocache.llm-backup.model}") String model) {
        return new OpenAiCompatibleProvider("backup", baseUrl, apiKey, model);
    }
}