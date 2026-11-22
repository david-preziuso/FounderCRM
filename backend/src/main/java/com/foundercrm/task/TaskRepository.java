package com.foundercrm.task;

import com.foundercrm.domain.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TaskRepository extends JpaRepository<TaskEntity, UUID> {

    Optional<TaskEntity> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

    List<TaskEntity> findByWorkspaceIdOrderByDueAtAsc(UUID workspaceId);

    List<TaskEntity> findByWorkspaceIdAndProspectIdOrderByDueAtAsc(UUID workspaceId, UUID prospectId);

    long countByWorkspaceIdAndStatusAndDueAtBefore(UUID workspaceId, TaskStatus status, Instant dueAt);
}
