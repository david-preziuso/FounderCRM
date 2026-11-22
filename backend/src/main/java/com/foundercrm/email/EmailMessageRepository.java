package com.foundercrm.email;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface EmailMessageRepository extends JpaRepository<EmailMessageEntity, UUID> {

    List<EmailMessageEntity> findByThreadIdOrderBySentAtAsc(UUID threadId);

    Optional<EmailMessageEntity> findByWorkspaceIdAndProviderMessageId(UUID workspaceId, String providerMessageId);

    long countByWorkspaceId(UUID workspaceId);
}
