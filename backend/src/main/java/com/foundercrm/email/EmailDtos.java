package com.foundercrm.email;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class EmailDtos {

    private EmailDtos() {
    }

    public record ThreadSummary(
            UUID id,
            String subject,
            String snippet,
            Instant lastMessageAt,
            boolean unanswered,
            UUID prospectId,
            String prospectName,
            String companyName,
            String provider
    ) {
    }

    public record MessageView(
            UUID id,
            String direction,
            String fromName,
            String fromEmail,
            String toEmails,
            String body,
            String deliveryState,
            Instant sentAt
    ) {
    }

    public record ThreadDetail(ThreadSummary thread, List<MessageView> messages) {
    }

    public record DraftRequest(@NotNull UUID prospectId, String instruction) {
    }

    public record DraftResponse(String subject, String body, String provider, boolean sendingAvailable) {
    }

    public record SendRequest(@NotNull UUID prospectId, @NotBlank String subject, @NotBlank String body, boolean confirm) {
    }

    public record SendResponse(boolean sent, String message, UUID messageId) {
    }

    public record SyncResponse(String provider, String status, String message, Instant lastSyncedAt) {
    }

    public record ConnectionView(String provider, String status, String accountEmail, String lastError, boolean configured) {
    }
}
