package com.foundercrm.email;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmailThreadRepository extends JpaRepository<EmailThreadEntity, UUID> {

    List<EmailThreadEntity> findByWorkspaceIdOrderByLastMessageAtDesc(UUID workspaceId);

    Optional<EmailThreadEntity> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

    List<EmailThreadEntity> findByWorkspaceIdAndProspectIdOrderByLastMessageAtDesc(UUID workspaceId, UUID prospectId);

    Optional<EmailThreadEntity> findByWorkspaceIdAndProviderThreadId(UUID workspaceId, String providerThreadId);

    long countByWorkspaceId(UUID workspaceId);
}
