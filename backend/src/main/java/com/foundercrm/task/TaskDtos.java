package com.foundercrm.task;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.UUID;

public final class TaskDtos {

    private TaskDtos() {
    }

    public record TaskResponse(
            UUID id,
            String title,
            String notes,
            Instant dueAt,
            String status,
            String source,
            UUID prospectId,
            String prospectName,
            UUID opportunityId,
            String opportunityName,
            UUID ownerId,
            Instant completedAt,
            boolean overdue
    ) {
    }

    public record SaveTaskRequest(
            @NotBlank @Size(max = 255) String title,
            @Size(max = 5000) String notes,
            Instant dueAt,
            UUID prospectId,
            UUID opportunityId
    ) {
    }
}
