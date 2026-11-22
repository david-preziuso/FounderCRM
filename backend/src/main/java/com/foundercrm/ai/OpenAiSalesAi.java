package com.foundercrm.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foundercrm.common.ApiException;
import com.foundercrm.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class OpenAiSalesAi implements SalesAi {

    private static final Logger log = LoggerFactory.getLogger(OpenAiSalesAi.class);

    private final AppProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OpenAiSalesAi(AppProperties properties, ObjectMapper objectMapper, HttpClient httpClient) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    @Override
    public String providerName() {
        return "openai";
    }

    @Override
    public AssistantCompletion respond(String question, AssistantContext context) {
        JsonNode json = complete(Prompts.ASSISTANT, "Question:\n" + question + "\n\nContext:\n" + clip(write(context)));
        List<SuggestedAction> actions = new ArrayList<>();
        if (json.path("actions").isArray()) {
            for (JsonNode node : json.path("actions")) {
                actions.add(new SuggestedAction(
                        text(node, "type"),
                        text(node, "label"),
                        uuid(node, "prospectId"),
                        uuid(node, "opportunityId"),
                        uuid(node, "recommendationId")));
            }
        }
        String answer = text(json, "answer");
        if (answer == null || answer.isBlank()) {
            throw ApiException.unavailable("The assistant returned an empty answer.");
        }
        return new AssistantCompletion(answer, actions);
    }

    @Override
    public EmailDraft draft(DraftContext context) {
        JsonNode json = complete(Prompts.DRAFT, write(context));
        String subject = text(json, "subject");
        String body = text(json, "body");
        if (subject == null || body == null) {
            throw ApiException.unavailable("The draft did not include a subject and body.");
        }
        return new EmailDraft(subject, body);
    }

    @Override
    public InsightResult insight(InsightContext context) {
        JsonNode json = complete(Prompts.INSIGHT, write(context));
        List<String> signals = new ArrayList<>();
        if (json.path("signals").isArray()) {
            json.path("signals").forEach(node -> {
                if (node.isTextual() && !node.asText().isBlank()) {
                    signals.add(node.asText());
                }
            });
        }
        String summary = text(json, "summary");
        if (summary == null || summary.isBlank()) {
            throw ApiException.unavailable("The summary came back empty.");
        }
        return new InsightResult(summary, signals, text(json, "nextAction"), json.path("stale").asBoolean(false));
    }

    private JsonNode complete(String system, String user) {
        try {
            var payload = objectMapper.createObjectNode();
            payload.put("model", properties.getAi().getOpenaiModel());
            payload.put("temperature", 0.2);
            payload.put("max_tokens", 700);
            payload.putObject("response_format").put("type", "json_object");
            var messages = payload.putArray("messages");
            messages.addObject().put("role", "system").put("content", system);
            messages.addObject().put("role", "user").put("content", clip(user));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.openai.com/v1/chat/completions"))
                    .timeout(Duration.ofSeconds(properties.getAi().getTimeoutSeconds()))
                    .header("Authorization", "Bearer " + properties.getAi().getOpenaiApiKey())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload)))
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("OpenAI request failed with status {}", response.statusCode());
                throw ApiException.unavailable("The assistant is unavailable right now.");
            }
            JsonNode root = objectMapper.readTree(response.body());
            String content = root.path("choices").path(0).path("message").path("content").asText(null);
            if (content == null || content.isBlank()) {
                throw ApiException.unavailable("The assistant returned an unexpected response.");
            }
            return objectMapper.readTree(content);
        } catch (ApiException exception) {
            throw exception;
        } catch (Exception exception) {
            log.warn("OpenAI request could not be completed: {}", exception.getClass().getSimpleName());
            throw ApiException.unavailable("The assistant could not complete that request.");
        }
    }

    private String write(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception exception) {
            throw ApiException.unavailable("Could not prepare assistant context.");
        }
    }

    private String clip(String value) {
        if (value.length() <= 12000) {
            return value;
        }
        return value.substring(0, 12000);
    }

    private String text(JsonNode node, String field) {
        JsonNode value = node.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        String text = value.asText();
        return text == null || text.isBlank() ? null : text.trim();
    }

    private UUID uuid(JsonNode node, String field) {
        String value = text(node, field);
        if (value == null) {
            return null;
        }
        try {
            return UUID.fromString(value);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
