package com.foundercrm.integration;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface SyncStateRepository extends JpaRepository<SyncStateEntity, UUID> {

    Optional<SyncStateEntity> findByWorkspaceIdAndProvider(UUID workspaceId, String provider);
}
