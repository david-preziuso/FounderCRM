package com.foundercrm.workspace;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MembershipRepository extends JpaRepository<MembershipEntity, UUID> {

    Optional<MembershipEntity> findFirstByUserIdOrderByCreatedAtAsc(UUID userId);

    Optional<MembershipEntity> findByWorkspaceIdAndUserId(UUID workspaceId, UUID userId);

    List<MembershipEntity> findByUserIdOrderByCreatedAtAsc(UUID userId);

    List<MembershipEntity> findByWorkspaceId(UUID workspaceId);
}
