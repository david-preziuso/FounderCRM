package com.foundercrm.ai;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AssistantMessageRepository extends JpaRepository<AssistantMessageEntity, UUID> {

    List<AssistantMessageEntity> findByConversationIdOrderByCreatedAtAsc(UUID conversationId);
}
