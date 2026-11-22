package com.foundercrm.prospect;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ProspectDtos {

    private ProspectDtos() {
    }

    public record ProspectResponse(
            UUID id,
            String firstName,
            String lastName,
            String email,
            String phone,
            String jobTitle,
            UUID companyId,
            String companyName,
            String industry,
            String website,
            String location,
            String leadSource,
            String relationshipStatus,
            List<String> tags,
            String notes,
            boolean archived,
            Instant lastContactedAt,
            Instant lastActivityAt,
            Instant createdAt,
            UUID ownerId,
            String ownerName
    ) {
    }

    public record SaveProspectRequest(
            @NotBlank @Size(max = 255) String firstName,
            @NotBlank @Size(max = 255) String lastName,
            @Email @Size(max = 255) String email,
            @Size(max = 255) String phone,
            @Size(max = 255) String jobTitle,
            UUID companyId,
            @Size(max = 255) String companyName,
            @Size(max = 255) String industry,
            @Size(max = 255) String website,
            @Size(max = 255) String location,
            @Size(max = 255) String leadSource,
            @NotBlank String relationshipStatus,
            List<@Size(max = 60) String> tags,
            @Size(max = 8000) String notes
    ) {
    }

    public record NoteRequest(@NotBlank @Size(max = 5000) String body) {
    }

    public record TimelineItem(String kind, String title, String body, Instant occurredAt, String direction) {
    }

    public record LinkedOpportunity(UUID id, String name, String stageName, long valueCents, String closedState) {
    }

    public record LinkedTask(UUID id, String title, Instant dueAt, String status) {
    }

    public record LinkedMeeting(UUID id, String title, Instant startsAt, Instant endsAt) {
    }

    public record ProspectDetail(
            ProspectResponse prospect,
            List<LinkedOpportunity> opportunities,
            List<TimelineItem> timeline,
            List<LinkedTask> tasks,
            List<LinkedMeeting> meetings
    ) {
    }

    public record DuplicateGroup(String reason, List<ProspectResponse> prospects) {
    }

    public record ImportResult(int created, int failed, List<String> errors) {
    }
}
