package com.foundercrm.workspace;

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
@Table(name = "workspaces")
public class WorkspaceEntity extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(name = "onboarding_completed", nullable = false)
    private boolean onboardingCompleted;
}
