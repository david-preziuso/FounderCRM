package com.foundercrm.ai;

import com.foundercrm.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "recommendation_decisions")
public class RecommendationDecisionEntity extends BaseEntity {

    @Column(name = "recommendation_id", nullable = false)
    private UUID recommendationId;

    @Column(name = "workspace_id", nullable = false)
    private UUID workspaceId;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false)
    private String decision;

    @Column(columnDefinition = "text")
    private String note;
}
