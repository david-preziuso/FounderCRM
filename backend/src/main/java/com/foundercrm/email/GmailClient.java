package com.foundercrm.email;

import com.fasterxml.jackson.databind.JsonNode;
import com.foundercrm.integration.GoogleHttp;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class GmailClient implements RemoteMailbox {

    private static final Pattern ADDRESS = Pattern.compile("<([^>]+)>");
    private final GoogleHttp http;

    public GmailClient(GoogleHttp http) {
        this.http = http;
    }

    @Override
    public List<RemoteMessage> listProspectMail(String accessToken, String query) {
        String url = "https://gmail.googleapis.com/gmail/v1/users/me/messages?maxResults=25&q="
                + URLEncoder.encode(query, StandardCharsets.UTF_8);
        JsonNode list = http.get(url, accessToken);
        List<RemoteMessage> messages = new ArrayList<>();
        if (!list.path("messages").isArray()) {
            return messages;
        }
        for (JsonNode item : list.path("messages")) {
            String id = item.path("id").asText(null);
            if (id == null) {
                continue;
            }
            JsonNode full = http.get("https://gmail.googleapis.com/gmail/v1/users/me/messages/" + id + "?format=full", accessToken);
            messages.add(parse(full));
        }
        return messages;
    }

    @Override
    public void send(String accessToken, String rawRfc822) {
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(rawRfc822.getBytes(StandardCharsets.UTF_8));
        http.postJson("https://gmail.googleapis.com/gmail/v1/users/me/messages/send", accessToken, Map.of("raw", raw));
    }

    private RemoteMessage parse(JsonNode message) {
        String from = header(message, "From");
        String to = header(message, "To");
        String subject = header(message, "Subject");
        long internal = message.path("internalDate").asLong(System.currentTimeMillis());
        return new RemoteMessage(
                message.path("id").asText(),
                message.path("threadId").asText(),
                address(from),
                name(from),
                to,
                subject == null ? "(no subject)" : subject,
                body(message.path("payload")),
                Instant.ofEpochMilli(internal));
    }

    private String header(JsonNode message, String name) {
        for (JsonNode header : message.path("payload").path("headers")) {
            if (name.equalsIgnoreCase(header.path("name").asText())) {
                return header.path("value").asText();
            }
        }
        return null;
    }

    private String body(JsonNode payload) {
        String direct = decode(payload.path("body").path("data").asText(null));
        if (direct != null && !direct.isBlank()) {
            return direct;
        }
        if (payload.path("parts").isArray()) {
            for (JsonNode part : payload.path("parts")) {
                if ("text/plain".equalsIgnoreCase(part.path("mimeType").asText())) {
                    String text = decode(part.path("body").path("data").asText(null));
                    if (text != null && !text.isBlank()) {
                        return text;
                    }
                }
                String nested = body(part);
                if (nested != null && !nested.isBlank()) {
                    return nested;
                }
            }
        }
        return messageSnippet(payload);
    }

    private String messageSnippet(JsonNode payload) {
        return "";
    }

    private String decode(String data) {
        if (data == null || data.isBlank()) {
            return null;
        }
        byte[] decoded = Base64.getUrlDecoder().decode(data);
        return new String(decoded, StandardCharsets.UTF_8);
    }

    private String address(String from) {
        if (from == null) {
            return "";
        }
        Matcher matcher = ADDRESS.matcher(from);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return from.trim();
    }

    private String name(String from) {
        if (from == null) {
            return null;
        }
        int angle = from.indexOf('<');
        if (angle > 0) {
            return from.substring(0, angle).replace("\"", "").trim();
        }
        return null;
    }
}
