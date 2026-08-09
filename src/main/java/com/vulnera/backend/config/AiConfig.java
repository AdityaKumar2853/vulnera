package com.vulnera.backend.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vulnera.backend.service.AiService;
import com.vulnera.backend.service.impl.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.concurrent.ConcurrentMapCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
@EnableCaching
public class AiConfig {

    @Bean
    public CacheManager cacheManager() {
        return new ConcurrentMapCacheManager("ai_explanations");
    }

    @Bean
    @ConditionalOnProperty(name = "vulnera.ai.provider", havingValue = "GEMINI")
    @Primary
    public AiService geminiAiService(
            @Value("${vulnera.ai.gemini.key:}") String apiKey,
            @Value("${vulnera.ai.gemini.model:gemini-3.5-flash-lite}") String modelName,
            ObjectMapper objectMapper) {
        return new GeminiAiServiceImpl(apiKey, modelName, objectMapper);
    }

    @Bean
    @ConditionalOnProperty(name = "vulnera.ai.provider", havingValue = "OPENAI")
    @Primary
    public AiService openAiService(
            @Value("${vulnera.ai.openai.key:}") String apiKey,
            ObjectMapper objectMapper) {
        return new OpenAiServiceImpl(apiKey, objectMapper);
    }

    @Bean
    @ConditionalOnProperty(name = "vulnera.ai.provider", havingValue = "MOCK", matchIfMissing = true)
    public AiService mockAiService() {
        return new MockAiServiceImpl();
    }
}
