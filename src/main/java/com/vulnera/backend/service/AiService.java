package com.vulnera.backend.service;

import com.vulnera.backend.dto.AiExplanationResponseDto;
import org.springframework.cache.annotation.Cacheable;

public interface AiService {
    @Cacheable(value = "ai_explanations", key = "#ruleId + '-' + #codeSnippet.hashCode() + '-' + #message")
    AiExplanationResponseDto getVulnerabilityExplanation(String ruleId, String codeSnippet, String message);
}
