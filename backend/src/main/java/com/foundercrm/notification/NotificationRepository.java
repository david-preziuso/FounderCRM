package com.foundercrm.notification;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<NotificationEntity, UUID> {

    List<NotificationEntity> findTop20ByWorkspaceIdAndUserIdOrderByCreatedAtDesc(UUID workspaceId, UUID userId);

    Optional<NotificationEntity> findByIdAndWorkspaceIdAndUserId(UUID id, UUID workspaceId, UUID userId);

    long countByWorkspaceIdAndUserIdAndReadAtIsNull(UUID workspaceId, UUID userId);
}
