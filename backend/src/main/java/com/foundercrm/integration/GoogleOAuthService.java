package com.foundercrm.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.foundercrm.calendar.CalendarConnectionEntity;
import com.foundercrm.calendar.CalendarConnectionRepository;
import com.foundercrm.common.ApiException;
import com.foundercrm.config.AppProperties;
import com.foundercrm.domain.ConnectionStatus;
import com.foundercrm.domain.ProviderType;
import com.foundercrm.email.EmailConnectionEntity;
import com.foundercrm.email.EmailConnectionRepository;
import com.foundercrm.security.JwtService;
import com.foundercrm.security.WorkspaceContext;
import com.foundercrm.workspace.MembershipRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

@Service
public class GoogleOAuthService {

    private final AppProperties properties;
    private final JwtService jwtService;
    private final GoogleTokenService tokens;
    private final EmailConnectionRepository emailConnections;
    private final CalendarConnectionRepository calendarConnections;
    private final MembershipRepository memberships;

    public GoogleOAuthService(AppProperties properties, JwtService jwtService, GoogleTokenService tokens,
                              EmailConnectionRepository emailConnections, CalendarConnectionRepository calendarConnections,
                              MembershipRepository memberships) {
        this.properties = properties;
        this.jwtService = jwtService;
        this.tokens = tokens;
        this.emailConnections = emailConnections;
        this.calendarConnections = calendarConnections;
        this.memberships = memberships;
    }

    public Map<String, String> start(WorkspaceContext context, String provider) {
        tokens.requireConfigured();
        String normalized = normalize(provider);
        String scopes = "gmail".equals(normalized)
                ? "https://www.googleapis.com/auth/gmail.readonly https://www.googleapis.com/auth/gmail.send https://www.googleapis.com/auth/userinfo.email"
                : "https://www.googleapis.com/auth/calendar.events https://www.googleapis.com/auth/userinfo.email";
        String state = jwtService.issueState(context.userId(), context.workspaceId(), normalized);
        String url = "https://accounts.google.com/o/oauth2/v2/auth?response_type=code&access_type=offline&prompt=consent"
                + "&client_id=" + enc(properties.getGoogle().getClientId())
                + "&redirect_uri=" + enc(properties.getGoogle().getRedirectUri())
                + "&scope=" + enc(scopes)
                + "&state=" + enc(state);
        return Map.of("authorizationUrl", url);
    }

    @Transactional
    public void callback(String code, String state, String error, HttpServletResponse response) throws IOException {
        if (error != null || code == null || state == null) {
            response.sendRedirect(properties.getFrontendOrigin() + "/app/settings?connection=error");
            return;
        }
        try {
            Claims claims = jwtService.parse(state);
            if (!"oauth-state".equals(claims.get("kind", String.class))) {
                throw ApiException.badRequest("OAuth state was not valid.");
            }
            UUID userId = UUID.fromString(claims.getSubject());
            UUID workspaceId = UUID.fromString(claims.get("workspaceId", String.class));
            String provider = normalize(claims.get("provider", String.class));
            memberships.findByWorkspaceIdAndUserId(workspaceId, userId)
                    .orElseThrow(() -> ApiException.forbidden("You do not have access to this workspace."));
            JsonNode token = tokens.exchange(code);
            String access = token.path("access_token").asText(null);
            if (access == null) {
                throw ApiException.unavailable("Google did not return an access token.");
            }
            String email = tokens.accountEmail(access);
            String refresh = token.path("refresh_token").asText(null);
            if ("gmail".equals(provider)) {
                EmailConnectionEntity connection = emailConnections.findByWorkspaceIdAndProvider(workspaceId, ProviderType.GMAIL)
                        .orElseGet(EmailConnectionEntity::new);
                connection.setWorkspaceId(workspaceId);
                connection.setUserId(userId);
                connection.setProvider(ProviderType.GMAIL);
                connection.setAccountEmail(email);
                connection.setStatus(ConnectionStatus.CONNECTED);
                connection.setScopes("gmail.readonly gmail.send");
                connection.setAccessTokenEnc(tokens.encrypt(access));
                if (refresh != null) {
                    connection.setRefreshTokenEnc(tokens.encrypt(refresh));
                }
                connection.setTokenExpiresAt(tokens.expiry(token));
                connection.setLastError(null);
                emailConnections.save(connection);
            } else {
                CalendarConnectionEntity connection = calendarConnections.findByWorkspaceIdAndProvider(workspaceId, ProviderType.GOOGLE_CALENDAR)
                        .orElseGet(CalendarConnectionEntity::new);
                connection.setWorkspaceId(workspaceId);
                connection.setUserId(userId);
                connection.setProvider(ProviderType.GOOGLE_CALENDAR);
                connection.setAccountEmail(email);
                connection.setStatus(ConnectionStatus.CONNECTED);
                connection.setScopes("calendar.events");
                connection.setAccessTokenEnc(tokens.encrypt(access));
                if (refresh != null) {
                    connection.setRefreshTokenEnc(tokens.encrypt(refresh));
                }
                connection.setTokenExpiresAt(tokens.expiry(token));
                connection.setLastError(null);
                calendarConnections.save(connection);
            }
            response.sendRedirect(properties.getFrontendOrigin() + "/app/settings?connected=" + provider);
        } catch (RuntimeException exception) {
            response.sendRedirect(properties.getFrontendOrigin() + "/app/settings?connection=error");
        }
    }

    private String normalize(String provider) {
        if ("gmail".equalsIgnoreCase(provider)) {
            return "gmail";
        }
        if ("calendar".equalsIgnoreCase(provider)) {
            return "calendar";
        }
        throw ApiException.badRequest("Choose gmail or calendar.");
    }

    private String enc(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
