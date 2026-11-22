package com.foundercrm.opportunity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PipelineStageRepository extends JpaRepository<PipelineStageEntity, UUID> {

    List<PipelineStageEntity> findByWorkspaceIdOrderByPositionAsc(UUID workspaceId);

    Optional<PipelineStageEntity> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

    Optional<PipelineStageEntity> findByWorkspaceIdAndNameIgnoreCase(UUID workspaceId, String name);
}
