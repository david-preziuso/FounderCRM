package com.foundercrm.calendar;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.UUID;

public final class CalendarDtos {

    private CalendarDtos() {
    }

    public record EventResponse(
            UUID id,
            String title,
            String description,
            String location,
            Instant startsAt,
            Instant endsAt,
            UUID prospectId,
            String prospectName,
            UUID opportunityId,
            boolean externalSync,
            String provider
    ) {
    }

    public record SaveEventRequest(
            @NotBlank String title,
            String description,
            String location,
            @NotNull Instant startsAt,
            @NotNull Instant endsAt,
            UUID prospectId,
            UUID opportunityId,
            boolean confirm
    ) {
    }

    public record SyncResponse(String status, String message, Instant lastSyncedAt, boolean external) {
    }

    public record ConnectionView(String provider, String status, String accountEmail, String lastError) {
    }
}
