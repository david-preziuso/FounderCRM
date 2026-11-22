package com.foundercrm.integration;

import com.foundercrm.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "integration_sync_state")
public class SyncStateEntity extends BaseEntity {

    @Column(name = "workspace_id", nullable = false)
    private UUID workspaceId;

    @Column(nullable = false)
    private String provider;

    @Column(nullable = false)
    private String status;

    @Column(name = "last_synced_at")
    private Instant lastSyncedAt;

    @Column(name = "sync_cursor", columnDefinition = "text")
    private String syncCursor;

    private String message;
}
