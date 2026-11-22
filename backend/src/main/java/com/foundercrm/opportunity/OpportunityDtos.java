package com.foundercrm.opportunity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class OpportunityDtos {

    private OpportunityDtos() {
    }

    public record ProspectRef(UUID id, String name, String email) {
    }

    public record OpportunityResponse(
            UUID id,
            String name,
            UUID companyId,
            String companyName,
            UUID stageId,
            String stageName,
            String closedState,
            int stageProbability,
            long valueCents,
            LocalDate expectedCloseDate,
            int probability,
            UUID ownerId,
            String ownerName,
            String description,
            Instant lastActivityAt,
            Instant createdAt,
            Instant updatedAt,
            boolean stale,
            List<ProspectRef> prospects
    ) {
    }

    public record SaveOpportunityRequest(
            @NotBlank @Size(max = 255) String name,
            UUID companyId,
            @NotNull UUID stageId,
            List<UUID> prospectIds,
            @NotNull @PositiveOrZero Long valueCents,
            LocalDate expectedCloseDate,
            Integer probability,
            @Size(max = 8000) String description
    ) {
    }

    public record StageChangeRequest(@NotNull UUID stageId) {
    }

    public record StageColumn(
            UUID id,
            String name,
            int position,
            int probability,
            String closedState,
            long totalValueCents,
            List<OpportunityResponse> opportunities
    ) {
    }

    public record PipelineResponse(
            List<StageColumn> stages,
            long totalPipelineValueCents,
            long openCount,
            long wonRevenueCents
    ) {
    }
}
