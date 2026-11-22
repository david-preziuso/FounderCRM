package com.foundercrm.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foundercrm.config.AppProperties;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

@Component
public class GoogleHttp {

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final Duration timeout;

    public GoogleHttp(HttpClient httpClient, ObjectMapper objectMapper, AppProperties properties) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.timeout = Duration.ofSeconds(Math.max(10, properties.getAi().getTimeoutSeconds()));
    }

    public JsonNode get(String url, String accessToken) {
        return send(HttpRequest.newBuilder(URI.create(url))
                .timeout(timeout)
                .header("Authorization", "Bearer " + accessToken)
                .GET()
                .build());
    }

    public JsonNode postJson(String url, String accessToken, Object body) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)));
            if (accessToken != null) {
                builder.header("Authorization", "Bearer " + accessToken);
            }
            return send(builder.build());
        } catch (IntegrationException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IntegrationException(0, false, "Could not reach Google.");
        }
    }

    public JsonNode postForm(String url, Map<String, String> form) {
        StringBuilder body = new StringBuilder();
        form.forEach((key, value) -> {
            if (value == null) {
                return;
            }
            if (!body.isEmpty()) {
                body.append('&');
            }
            body.append(URLEncoder.encode(key, StandardCharsets.UTF_8))
                    .append('=')
                    .append(URLEncoder.encode(value, StandardCharsets.UTF_8));
        });
        return send(HttpRequest.newBuilder(URI.create(url))
                .timeout(timeout)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .build());
    }

    private JsonNode send(HttpRequest request) {
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 401 || response.statusCode() == 403) {
                throw new IntegrationException(response.statusCode(), true, "Google authorization was rejected.");
            }
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IntegrationException(response.statusCode(), false, "Google returned status " + response.statusCode() + ".");
            }
            if (response.body() == null || response.body().isBlank()) {
                return objectMapper.createObjectNode();
            }
            return objectMapper.readTree(response.body());
        } catch (IntegrationException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IntegrationException(0, false, "Could not reach Google.");
        }
    }
}
