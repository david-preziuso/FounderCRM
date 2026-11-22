package com.foundercrm.opportunity;

import com.foundercrm.common.BaseEntity;
import com.foundercrm.domain.ClosedState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "pipeline_stages")
public class PipelineStageEntity extends BaseEntity {

    @Column(name = "workspace_id", nullable = false)
    private UUID workspaceId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private int probability;

    @Enumerated(EnumType.STRING)
    @Column(name = "closed_state", nullable = false)
    private ClosedState closedState;
}
