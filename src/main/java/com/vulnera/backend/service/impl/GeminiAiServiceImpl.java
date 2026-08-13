package com.vulnera.backend.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vulnera.backend.dto.AiExplanationResponseDto;
import com.vulnera.backend.service.AiService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.web.client.RestTemplate;

import java.util.*;

public class GeminiAiServiceImpl implements AiService {
    private static final Logger log = LoggerFactory.getLogger(GeminiAiServiceImpl.class);

    private final String apiKey;
    private final String modelName;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public GeminiAiServiceImpl(
            @Value("${vulnera.ai.gemini.key:}") String apiKey,
            @Value("${vulnera.ai.gemini.model:gemini-3.5-flash-lite}") String modelName,
            ObjectMapper objectMapper) {
        this.apiKey = apiKey;
        this.modelName = modelName;
        this.restTemplate = new RestTemplate();
        this.objectMapper = objectMapper;
    }

    @Override
    public AiExplanationResponseDto getVulnerabilityExplanation(String ruleId, String codeSnippet, String message) {
        log.info("Requesting Gemini AI explanation using model '{}' for rule: {}", modelName, ruleId);
        
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new IllegalStateException("Gemini API Key is not configured. Please set vulnera.ai.gemini.key.");
        }

        String prompt = String.format(
            "You are a senior secure code audit system. Analyze the following code snippet showing a vulnerability identified by rule '%s' (details: %s):\n" +
            "```\n%s\n```\n" +
            "Provide a detailed, structural analysis. Your response must be in valid JSON format matching this schema:\n" +
            "{\n" +
            "  \"explanation\": \"Clear, professional description of the vulnerability and why the code is unsafe\",\n" +
            "  \"risk\": \"Severity rating and the specific impact if exploited\",\n" +
            "  \"remediation\": \"Step-by-step description of how to fix this vulnerability secure-by-default\",\n" +
            "  \"secureExample\": \"Corrected Java code snippet using secure patterns (e.g. prepared statement, path bounds)\",\n" +
            "  \"owaspReference\": \"OWASP Top 10 category name and hyperlink reference\",\n" +
            "  \"exploitationScenario\": \"Theoretical explanation showing how an attacker could exploit this vulnerability, including sample HTTP inputs, query payloads, or attack paths\",\n" +
            "  \"reproductionSteps\": \"Step-by-step instructions to safely test, trace, and verify the vulnerability in a local development sandbox environment\"\n" +
            "}\n" +
            "Return only the raw JSON string without any wrapping markdown blocks.",
            ruleId, message, codeSnippet
        );

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            // Construct payload following Gemini structure
            Map<String, Object> requestBody = new HashMap<>();
            
            Map<String, Object> contentPart = new HashMap<>();
            contentPart.put("parts", Collections.singletonList(Collections.singletonMap("text", prompt)));
            requestBody.put("contents", Collections.singletonList(contentPart));

            if (modelName.contains("1.5") || modelName.contains("2.0") || modelName.contains("3.")) {
                Map<String, Object> generationConfig = new HashMap<>();
                generationConfig.put("responseMimeType", "application/json");
                requestBody.put("generationConfig", generationConfig);
            }

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
            
            String url = "https://generativelanguage.googleapis.com/v1/models/" + modelName + ":generateContent?key=" + apiKey;
            
            ResponseEntity<Map> response = restTemplate.postForEntity(url, entity, Map.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                List candidates = (List) response.getBody().get("candidates");
                if (candidates != null && !candidates.isEmpty()) {
                    Map candidate = (Map) candidates.get(0);
                    Map content = (Map) candidate.get("content");
                    if (content != null) {
                        List parts = (List) content.get("parts");
                        if (parts != null && !parts.isEmpty()) {
                            Map part = (Map) parts.get(0);
                            String text = (String) part.get("text");
                            return objectMapper.readValue(text, AiExplanationResponseDto.class);
                        }
                    }
                }
            }
            throw new RuntimeException("Empty or malformed candidate response from Gemini.");
        } catch (org.springframework.web.client.HttpStatusCodeException e) {
            String errorBody = e.getResponseBodyAsString();
            log.error("Google Gemini API HTTP Error: {}", errorBody);
            throw new com.vulnera.backend.exception.BadRequestException("Google Gemini API Error: " + errorBody);
        } catch (Exception e) {
            log.error("Gemini query failed: ", e);
            throw new com.vulnera.backend.exception.BadRequestException("Gemini query failed: " + e.getMessage());
        }
    }
}
