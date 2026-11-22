package com.foundercrm.ai;

import java.time.Instant;
import java.util.UUID;

public final class RecommendationDtos {

    private RecommendationDtos() {
    }

    public record RecommendationResponse(
            UUID id,
            String type,
            String status,
            String priority,
            String title,
            String explanation,
            String evidence,
            UUID prospectId,
            String prospectName,
            String companyName,
            UUID opportunityId,
            String opportunityName,
            UUID suggestedStageId,
            String suggestedStageName,
            Instant suggestedDueAt,
            Instant createdAt
    ) {
    }

    public record DecisionRequest(Instant dueAt) {
    }

    public record GenerateResult(int created, long pending) {
    }
}
