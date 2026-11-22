package com.foundercrm.ai;

import com.foundercrm.domain.RecommendationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RecommendationRepository extends JpaRepository<RecommendationEntity, UUID> {

    Optional<RecommendationEntity> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

    Optional<RecommendationEntity> findByWorkspaceIdAndDedupeKey(UUID workspaceId, String dedupeKey);

    List<RecommendationEntity> findByWorkspaceIdAndStatusOrderByCreatedAtDesc(UUID workspaceId, RecommendationStatus status);

    List<RecommendationEntity> findByWorkspaceIdOrderByCreatedAtDesc(UUID workspaceId);

    List<RecommendationEntity> findByWorkspaceIdAndProspectIdOrderByCreatedAtDesc(UUID workspaceId, UUID prospectId);

    long countByWorkspaceIdAndStatus(UUID workspaceId, RecommendationStatus status);
}
