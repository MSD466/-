package com.graduation.resume.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.graduation.resume.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.*;

/**
 * DeepSeek 大语言模型统一封装服务
 * 支持结构化 JSON 输出约束、超时重试与异常降级标识
 */
@Service
public class DeepSeekClient {
    private static final Logger log = LoggerFactory.getLogger(DeepSeekClient.class);

    private final AppProperties appProperties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public DeepSeekClient(AppProperties appProperties, ObjectMapper objectMapper) {
        this.appProperties = appProperties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    public boolean isConfigured() {
        String key = appProperties.getDeepseek().getApiKey();
        return key != null && !key.isBlank() && !key.startsWith("sk-your-");
    }

    /**
     * 调用 DeepSeek 返回严格 JSON 字符串；失败或未配置 Key 时返回 Optional.empty() 以便业务层降级
     */
    public Optional<String> chatJson(String systemPrompt, String userPrompt) {
        List<Map<String, String>> messages = List.of(
                Map.of("role", "system", "content", systemPrompt),
                Map.of("role", "user", "content", userPrompt)
        );
        return chat(messages, true);
    }

    /**
     * 多轮对话调用
     */
    public Optional<String> chatMessages(List<Map<String, String>> messages) {
        return chat(messages, false);
    }

    private Optional<String> chat(List<Map<String, String>> messages, boolean jsonMode) {
        if (!isConfigured()) {
            log.info("DeepSeek API Key 未配置，自动启用本地降级引擎");
            return Optional.empty();
        }

        AppProperties.DeepSeek cfg = appProperties.getDeepseek();
        String endpoint = cfg.getBaseUrl().replaceAll("/+$", "") + "/chat/completions";

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", cfg.getModel());
        body.put("messages", messages);
        body.put("temperature", jsonMode ? 0.1 : 0.6);
        if (jsonMode) {
            body.put("response_format", Map.of("type", "json_object"));
        }

        int maxAttempts = Math.max(1, cfg.getMaxRetries() + 1);
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                String requestJson = objectMapper.writeValueAsString(body);
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(endpoint))
                        .timeout(Duration.ofSeconds(cfg.getTimeoutSeconds()))
                        .header("Content-Type", "application/json")
                        .header("Authorization", "Bearer " + cfg.getApiKey())
                        .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                        .build();

                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    JsonNode root = objectMapper.readTree(response.body());
                    String content = root.path("choices").path(0).path("message").path("content").asText("");
                    if (!content.isBlank()) {
                        return Optional.of(cleanJsonFence(content));
                    }
                } else {
                    log.warn("DeepSeek HTTP {} (attempt {}/{}): {}", response.statusCode(), attempt, maxAttempts, response.body());
                }
            } catch (Exception e) {
                log.warn("DeepSeek 调用异常 (attempt {}/{}): {}", attempt, maxAttempts, e.getMessage());
            }
        }
        return Optional.empty();
    }

    private String cleanJsonFence(String content) {
        String trimmed = content.trim();
        if (trimmed.startsWith("```json")) {
            trimmed = trimmed.substring(7);
        } else if (trimmed.startsWith("```")) {
            trimmed = trimmed.substring(3);
        }
        if (trimmed.endsWith("```")) {
            trimmed = trimmed.substring(0, trimmed.length() - 3);
        }
        return trimmed.trim();
    }
}
