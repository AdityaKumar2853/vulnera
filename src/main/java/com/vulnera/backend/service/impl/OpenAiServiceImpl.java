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

public class OpenAiServiceImpl implements AiService {
    private static final Logger log = LoggerFactory.getLogger(OpenAiServiceImpl.class);

    private final String apiKey;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public OpenAiServiceImpl(
            @Value("${vulnera.ai.openai.key:}") String apiKey,
            ObjectMapper objectMapper) {
        this.apiKey = apiKey;
        this.restTemplate = new RestTemplate();
        this.objectMapper = objectMapper;
    }

    @Override
    public AiExplanationResponseDto getVulnerabilityExplanation(String ruleId, String codeSnippet, String message) {
        log.info("Requesting OpenAI AI explanation for rule: {}", ruleId);
        
        if (apiKey == null || apiKey.trim().isEmpty()) {
            throw new IllegalStateException("OpenAI API Key is not configured. Please set vulnera.ai.openai.key.");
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
            "Do not include any wrapping markdown formatting (such as ```json) outside the JSON. Return only the raw JSON string.",
            ruleId, message, codeSnippet
        );

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(apiKey);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("model", "gpt-4o-mini");
            
            List<Map<String, String>> messages = new ArrayList<>();
            Map<String, String> userMessage = new HashMap<>();
            userMessage.put("role", "user");
            userMessage.put("content", prompt);
            messages.add(userMessage);
            requestBody.put("messages", messages);
            
            Map<String, String> responseFormat = new HashMap<>();
            responseFormat.put("type", "json_object");
            requestBody.put("response_format", responseFormat);

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);
            ResponseEntity<Map> response = restTemplate.postForEntity(
                "https://api.openai.com/v1/chat/completions",
                entity,
                Map.class
            );

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                List choices = (List) response.getBody().get("choices");
                if (choices != null && !choices.isEmpty()) {
                    Map choice = (Map) choices.get(0);
                    Map responseMessage = (Map) choice.get("message");
                    if (responseMessage != null) {
                        String content = (String) responseMessage.get("content");
                        return objectMapper.readValue(content, AiExplanationResponseDto.class);
                    }
                }
            }
            throw new RuntimeException("Empty or malformed completion response from OpenAI.");
        } catch (Exception e) {
            log.warn("OpenAI query failed (check your API key credentials). Falling back to local mock advisor. Error: {}", e.getMessage());
            return new MockAiServiceImpl().getVulnerabilityExplanation(ruleId, codeSnippet, message);
        }
    }
}
