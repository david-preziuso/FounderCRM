package com.foundercrm.activity;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ActivityRepository extends JpaRepository<ActivityEntity, UUID> {

    List<ActivityEntity> findTop30ByWorkspaceIdOrderByOccurredAtDesc(UUID workspaceId);

    List<ActivityEntity> findByWorkspaceIdAndProspectIdOrderByOccurredAtDesc(UUID workspaceId, UUID prospectId);

    long countByWorkspaceId(UUID workspaceId);

    void deleteByWorkspaceIdAndProspectId(UUID workspaceId, UUID prospectId);
}
