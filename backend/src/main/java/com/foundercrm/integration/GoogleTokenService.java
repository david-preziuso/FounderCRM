package com.foundercrm.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.foundercrm.common.ApiException;
import com.foundercrm.config.AppProperties;
import com.foundercrm.security.CryptoService;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class GoogleTokenService {

    private final AppProperties properties;
    private final GoogleHttp http;
    private final CryptoService crypto;

    public GoogleTokenService(AppProperties properties, GoogleHttp http, CryptoService crypto) {
        this.properties = properties;
        this.http = http;
        this.crypto = crypto;
    }

    public void requireConfigured() {
        if (!properties.getGoogle().isConfigured()) {
            throw ApiException.badRequest("Google OAuth is not configured. Add GOOGLE_CLIENT_ID and GOOGLE_CLIENT_SECRET. Demo mode does not need them.");
        }
    }

    public JsonNode exchange(String code) {
        requireConfigured();
        Map<String, String> form = new LinkedHashMap<>();
        form.put("code", code);
        form.put("client_id", properties.getGoogle().getClientId());
        form.put("client_secret", properties.getGoogle().getClientSecret());
        form.put("redirect_uri", properties.getGoogle().getRedirectUri());
        form.put("grant_type", "authorization_code");
        return http.postForm("https://oauth2.googleapis.com/token", form);
    }

    public JsonNode refresh(String refreshToken) {
        requireConfigured();
        Map<String, String> form = new LinkedHashMap<>();
        form.put("refresh_token", refreshToken);
        form.put("client_id", properties.getGoogle().getClientId());
        form.put("client_secret", properties.getGoogle().getClientSecret());
        form.put("grant_type", "refresh_token");
        return http.postForm("https://oauth2.googleapis.com/token", form);
    }

    public String accountEmail(String accessToken) {
        JsonNode profile = http.get("https://www.googleapis.com/oauth2/v2/userinfo", accessToken);
        return profile.path("email").asText(null);
    }

    public String encrypt(String value) {
        return crypto.encrypt(value);
    }

    public String decrypt(String value) {
        return crypto.decrypt(value);
    }

    public Instant expiry(JsonNode token) {
        long seconds = token.path("expires_in").asLong(3600);
        return Instant.now().plusSeconds(Math.max(60, seconds - 60));
    }
}
