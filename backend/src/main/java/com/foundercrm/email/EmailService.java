package com.foundercrm.email;

import com.fasterxml.jackson.databind.JsonNode;
import com.foundercrm.activity.ActivityRecorder;
import com.foundercrm.ai.AssistantService;
import com.foundercrm.common.ApiException;
import com.foundercrm.common.Text;
import com.foundercrm.domain.ActivityType;
import com.foundercrm.domain.ConnectionStatus;
import com.foundercrm.domain.DeliveryState;
import com.foundercrm.domain.EmailDirection;
import com.foundercrm.domain.ProviderType;
import com.foundercrm.integration.IntegrationException;
import com.foundercrm.integration.SyncStateEntity;
import com.foundercrm.integration.SyncStateRepository;
import com.foundercrm.integration.GoogleTokenService;
import com.foundercrm.prospect.ProspectEntity;
import com.foundercrm.prospect.ProspectRepository;
import com.foundercrm.security.WorkspaceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class EmailService {

    private final EmailThreadRepository threads;
    private final EmailMessageRepository messages;
    private final EmailConnectionRepository connections;
    private final ProspectRepository prospects;
    private final SyncStateRepository syncStates;
    private final RemoteMailbox mailbox;
    private final GoogleTokenService tokens;
    private final AssistantService assistant;
    private final ActivityRecorder activities;

    public EmailService(EmailThreadRepository threads, EmailMessageRepository messages, EmailConnectionRepository connections,
                        ProspectRepository prospects, SyncStateRepository syncStates, RemoteMailbox mailbox,
                        GoogleTokenService tokens, AssistantService assistant, ActivityRecorder activities) {
        this.threads = threads;
        this.messages = messages;
        this.connections = connections;
        this.prospects = prospects;
        this.syncStates = syncStates;
        this.mailbox = mailbox;
        this.tokens = tokens;
        this.assistant = assistant;
        this.activities = activities;
    }

    @Transactional(readOnly = true)
    public List<EmailDtos.ThreadSummary> list(WorkspaceContext context) {
        return threads.findByWorkspaceIdOrderByLastMessageAtDesc(context.workspaceId()).stream()
                .map(thread -> toSummary(context.workspaceId(), thread))
                .toList();
    }

    @Transactional(readOnly = true)
    public EmailDtos.ThreadDetail detail(WorkspaceContext context, UUID id) {
        EmailThreadEntity thread = threads.findByIdAndWorkspaceId(id, context.workspaceId())
                .orElseThrow(() -> ApiException.notFound("Conversation not found."));
        List<EmailDtos.MessageView> views = messages.findByThreadIdOrderBySentAtAsc(id).stream()
                .map(message -> new EmailDtos.MessageView(
                        message.getId(),
                        message.getDirection().name(),
                        message.getFromName(),
                        message.getFromEmail(),
                        message.getToEmails(),
                        message.getBodyText(),
                        message.getDeliveryState().name(),
                        message.getSentAt()))
                .toList();
        return new EmailDtos.ThreadDetail(toSummary(context.workspaceId(), thread), views);
    }

    @Transactional(readOnly = true)
    public EmailDtos.DraftResponse draft(WorkspaceContext context, UUID prospectId, String instruction) {
        var draft = assistant.draft(context, prospectId, instruction);
        return new EmailDtos.DraftResponse(draft.subject(), draft.body(), assistantProvider(), sendingAvailable(context.workspaceId()));
    }

    @Transactional
    public EmailDtos.SendResponse send(WorkspaceContext context, EmailDtos.SendRequest request) {
        if (!request.confirm()) {
            throw ApiException.badRequest("Confirm the send before FounderCRM contacts Gmail.");
        }
        ProspectEntity prospect = prospects.findByIdAndWorkspaceId(request.prospectId(), context.workspaceId())
                .orElseThrow(() -> ApiException.notFound("Prospect not found."));
        if (prospect.getEmail() == null) {
            throw ApiException.badRequest("This prospect does not have an email address.");
        }
        EmailConnectionEntity gmail = gmailConnection(context.workspaceId());
        if (gmail == null || gmail.getStatus() != ConnectionStatus.CONNECTED || gmail.getScopes() == null || !gmail.getScopes().contains("gmail.send")) {
            throw ApiException.unprocessable("SEND_UNAVAILABLE", "Sending requires a connected Gmail account with send permission. Nothing was sent.");
        }
        String from = gmail.getAccountEmail() == null ? "me" : gmail.getAccountEmail();
        String raw = "From: " + from + "\r\nTo: " + prospect.getEmail() + "\r\nSubject: " + request.subject().replace("\r", "").replace("\n", " ")
                + "\r\nContent-Type: text/plain; charset=UTF-8\r\n\r\n" + request.body();
        try {
            mailbox.send(accessToken(gmail), raw);
        } catch (IntegrationException exception) {
            markFailure(gmail, exception);
            throw ApiException.unavailable(exception.isUnauthorized()
                    ? "Gmail authorization expired. Reconnect the account. Nothing was sent."
                    : "Gmail could not send that message. Nothing was marked as sent.");
        }
        EmailMessageEntity saved = storeOutbound(context, prospect, request.subject(), request.body(), DeliveryState.SENT, from);
        activities.record(context.workspaceId(), context.userId(), prospect.getId(), null, ActivityType.EMAIL,
                "Email sent", request.subject(), Instant.now());
        return new EmailDtos.SendResponse(true, "Sent through Gmail.", saved.getId());
    }

    @Transactional
    public EmailDtos.SendResponse keepDraft(WorkspaceContext context, EmailDtos.SendRequest request) {
        ProspectEntity prospect = prospects.findByIdAndWorkspaceId(request.prospectId(), context.workspaceId())
                .orElseThrow(() -> ApiException.notFound("Prospect not found."));
        EmailMessageEntity saved = storeOutbound(context, prospect, request.subject(), request.body(), DeliveryState.DRAFT,
                "alex@lumenpath.dev");
        activities.record(context.workspaceId(), context.userId(), prospect.getId(), null, ActivityType.NOTE,
                "Draft saved", request.subject(), Instant.now());
        return new EmailDtos.SendResponse(false, "Draft saved in FounderCRM. It was not sent.", saved.getId());
    }

    @Transactional
    public EmailDtos.SyncResponse sync(WorkspaceContext context) {
        EmailConnectionEntity gmail = gmailConnection(context.workspaceId());
        if (gmail == null || gmail.getStatus() != ConnectionStatus.CONNECTED) {
            return touchSync(context.workspaceId(), "DEMO", "Demo mailbox is stored in FounderCRM. Connect Gmail to sync a real account.");
        }
        List<String> addresses = prospects.findByWorkspaceIdAndArchivedFalse(context.workspaceId()).stream()
                .map(ProspectEntity::getEmail)
                .filter(Objects::nonNull)
                .limit(20)
                .toList();
        if (addresses.isEmpty()) {
            return touchSync(context.workspaceId(), "IDLE", "Add prospects with email addresses before syncing.");
        }
        String query = addresses.stream().map(email -> "(from:" + email + " OR to:" + email + ")").reduce((a, b) -> a + " OR " + b).orElse("");
        try {
            List<RemoteMailbox.RemoteMessage> remote = mailbox.listProspectMail(accessToken(gmail), query);
            int stored = 0;
            List<ProspectEntity> people = prospects.findByWorkspaceIdAndArchivedFalse(context.workspaceId());
            for (RemoteMailbox.RemoteMessage item : remote) {
                if (messages.findByWorkspaceIdAndProviderMessageId(context.workspaceId(), item.providerMessageId()).isPresent()) {
                    continue;
                }
                ProspectEntity match = EmailMatcher.match(people, item.fromEmail(), item.toEmails());
                if (match == null) {
                    continue;
                }
                EmailThreadEntity thread = threads.findByWorkspaceIdAndProviderThreadId(context.workspaceId(), item.providerThreadId())
                        .orElseGet(() -> newThread(context.workspaceId(), match.getId(), item.providerThreadId(), item.subject()));
                EmailMessageEntity message = new EmailMessageEntity();
                message.setThreadId(thread.getId());
                message.setWorkspaceId(context.workspaceId());
                message.setProviderMessageId(item.providerMessageId());
                message.setFromEmail(item.fromEmail() == null ? "" : item.fromEmail());
                message.setFromName(item.fromName());
                message.setToEmails(item.toEmails());
                boolean inbound = match.getEmail() != null && match.getEmail().equalsIgnoreCase(item.fromEmail());
                message.setDirection(inbound ? EmailDirection.INBOUND : EmailDirection.OUTBOUND);
                message.setSubject(item.subject());
                message.setBodyText(Text.blankToNull(item.body()) == null ? "(No plain-text body was returned.)" : item.body());
                message.setDeliveryState(inbound ? DeliveryState.RECEIVED : DeliveryState.SENT);
                message.setSentAt(item.sentAt() == null ? Instant.now() : item.sentAt());
                messages.save(message);
                thread.setLastMessageAt(message.getSentAt());
                thread.setSnippet(Text.clip(message.getBodyText(), 180));
                thread.setUnanswered(message.getDirection() == EmailDirection.OUTBOUND);
                thread.setProspectId(match.getId());
                stored++;
            }
            gmail.setLastError(null);
            gmail.setStatus(ConnectionStatus.CONNECTED);
            return touchSync(context.workspaceId(), "OK", "Synced " + stored + " new prospect message" + (stored == 1 ? "" : "s") + ".");
        } catch (IntegrationException exception) {
            markFailure(gmail, exception);
            return touchSync(context.workspaceId(), exception.isUnauthorized() ? "EXPIRED" : "ERROR",
                    exception.isUnauthorized() ? "Gmail authorization expired. Reconnect the account." : "Gmail sync failed. Try again in a moment.");
        }
    }

    @Transactional(readOnly = true)
    public EmailDtos.ConnectionView connection(WorkspaceContext context) {
        EmailConnectionEntity gmail = gmailConnection(context.workspaceId());
        EmailConnectionEntity mock = connections.findByWorkspaceIdAndProvider(context.workspaceId(), ProviderType.MOCK).orElse(null);
        if (gmail != null && gmail.getStatus() == ConnectionStatus.CONNECTED) {
            return new EmailDtos.ConnectionView("GMAIL", gmail.getStatus().name(), gmail.getAccountEmail(), gmail.getLastError(), true);
        }
        if (mock != null) {
            return new EmailDtos.ConnectionView("MOCK", mock.getStatus().name(), mock.getAccountEmail(), null, false);
        }
        return new EmailDtos.ConnectionView("NONE", "DISCONNECTED", null, null, false);
    }

    @Transactional
    public void disconnect(WorkspaceContext context) {
        connections.findByWorkspaceIdAndProvider(context.workspaceId(), ProviderType.GMAIL).ifPresent(connection -> {
            connection.setStatus(ConnectionStatus.DISCONNECTED);
            connection.setAccessTokenEnc(null);
            connection.setRefreshTokenEnc(null);
            connection.setTokenExpiresAt(null);
        });
    }

    private EmailMessageEntity storeOutbound(WorkspaceContext context, ProspectEntity prospect, String subject, String body,
                                             DeliveryState state, String from) {
        EmailThreadEntity thread = threads.findByWorkspaceIdAndProspectIdOrderByLastMessageAtDesc(context.workspaceId(), prospect.getId())
                .stream().findFirst().orElseGet(() -> newThread(context.workspaceId(), prospect.getId(), null, subject));
        EmailMessageEntity message = new EmailMessageEntity();
        message.setThreadId(thread.getId());
        message.setWorkspaceId(context.workspaceId());
        message.setFromEmail(from);
        message.setFromName("You");
        message.setToEmails(prospect.getEmail());
        message.setDirection(EmailDirection.OUTBOUND);
        message.setSubject(subject);
        message.setBodyText(body);
        message.setDeliveryState(state);
        message.setSentAt(Instant.now());
        messages.save(message);
        thread.setLastMessageAt(message.getSentAt());
        thread.setSnippet(Text.clip(body, 180));
        thread.setSubject(subject);
        thread.setUnanswered(state == DeliveryState.SENT);
        return message;
    }

    private EmailThreadEntity newThread(UUID workspaceId, UUID prospectId, String providerThreadId, String subject) {
        EmailThreadEntity thread = new EmailThreadEntity();
        thread.setWorkspaceId(workspaceId);
        thread.setProspectId(prospectId);
        thread.setProvider(providerThreadId == null ? ProviderType.MOCK : ProviderType.GMAIL);
        thread.setProviderThreadId(providerThreadId);
        thread.setSubject(subject == null ? "(no subject)" : Text.clip(subject, 240));
        thread.setUnanswered(false);
        return threads.save(thread);
    }

    private EmailDtos.ThreadSummary toSummary(UUID workspaceId, EmailThreadEntity thread) {
        ProspectEntity prospect = thread.getProspectId() == null ? null : prospects.findByIdAndWorkspaceId(thread.getProspectId(), workspaceId).orElse(null);
        return new EmailDtos.ThreadSummary(
                thread.getId(),
                thread.getSubject(),
                thread.getSnippet(),
                thread.getLastMessageAt(),
                thread.isUnanswered(),
                thread.getProspectId(),
                prospect == null ? null : prospect.displayName(),
                prospect != null && prospect.getCompany() != null ? prospect.getCompany().getName() : null,
                thread.getProvider().name());
    }

    private EmailConnectionEntity gmailConnection(UUID workspaceId) {
        return connections.findByWorkspaceIdAndProvider(workspaceId, ProviderType.GMAIL).orElse(null);
    }

    private boolean sendingAvailable(UUID workspaceId) {
        EmailConnectionEntity gmail = gmailConnection(workspaceId);
        return gmail != null && gmail.getStatus() == ConnectionStatus.CONNECTED && gmail.getScopes() != null && gmail.getScopes().contains("gmail.send");
    }

    private String assistantProvider() {
        return "workspace";
    }

    private String accessToken(EmailConnectionEntity connection) {
        if (connection.getTokenExpiresAt() == null || connection.getTokenExpiresAt().isAfter(Instant.now().plusSeconds(30))) {
            String current = tokens.decrypt(connection.getAccessTokenEnc());
            if (current != null) {
                return current;
            }
        }
        String refresh = tokens.decrypt(connection.getRefreshTokenEnc());
        if (refresh == null) {
            throw new IntegrationException(401, true, "Missing refresh token.");
        }
        JsonNode token = tokens.refresh(refresh);
        String access = token.path("access_token").asText(null);
        if (access == null) {
            throw new IntegrationException(401, true, "Google did not return an access token.");
        }
        connection.setAccessTokenEnc(tokens.encrypt(access));
        if (token.hasNonNull("refresh_token")) {
            connection.setRefreshTokenEnc(tokens.encrypt(token.get("refresh_token").asText()));
        }
        connection.setTokenExpiresAt(tokens.expiry(token));
        return access;
    }

    private void markFailure(EmailConnectionEntity connection, IntegrationException exception) {
        connection.setStatus(exception.isUnauthorized() ? ConnectionStatus.EXPIRED : ConnectionStatus.ERROR);
        connection.setLastError(Text.clip(exception.getMessage(), 240));
    }

    private EmailDtos.SyncResponse touchSync(UUID workspaceId, String status, String message) {
        SyncStateEntity state = syncStates.findByWorkspaceIdAndProvider(workspaceId, "GMAIL")
                .orElseGet(() -> {
                    SyncStateEntity created = new SyncStateEntity();
                    created.setWorkspaceId(workspaceId);
                    created.setProvider("GMAIL");
                    return created;
                });
        state.setStatus(status);
        state.setMessage(Text.clip(message, 240));
        state.setLastSyncedAt(Instant.now());
        syncStates.save(state);
        return new EmailDtos.SyncResponse("GMAIL", status, message, state.getLastSyncedAt());
    }
}
