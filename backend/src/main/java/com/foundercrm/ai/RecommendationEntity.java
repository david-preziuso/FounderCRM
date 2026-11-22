package com.foundercrm.ai;

import com.foundercrm.common.BaseEntity;
import com.foundercrm.domain.Priority;
import com.foundercrm.domain.RecommendationStatus;
import com.foundercrm.domain.RecommendationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "ai_recommendations")
public class RecommendationEntity extends BaseEntity {

    @Column(name = "workspace_id", nullable = false)
    private UUID workspaceId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RecommendationType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RecommendationStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Priority priority;

    @Column(nullable = false)
    private String title;

    @Column(nullable = false, columnDefinition = "text")
    private String explanation;

    @Column(columnDefinition = "text")
    private String evidence;

    @Column(name = "prospect_id")
    private UUID prospectId;

    @Column(name = "opportunity_id")
    private UUID opportunityId;

    @Column(name = "suggested_stage_id")
    private UUID suggestedStageId;

    @Column(name = "suggested_due_at")
    private Instant suggestedDueAt;

    @Column(name = "dedupe_key", nullable = false)
    private String dedupeKey;
}
