package com.foundercrm.task;

import com.foundercrm.activity.ActivityRecorder;
import com.foundercrm.common.ApiException;
import com.foundercrm.common.Text;
import com.foundercrm.domain.ActivityType;
import com.foundercrm.domain.TaskSource;
import com.foundercrm.domain.TaskStatus;
import com.foundercrm.opportunity.OpportunityRepository;
import com.foundercrm.prospect.ProspectEntity;
import com.foundercrm.prospect.ProspectRepository;
import com.foundercrm.security.WorkspaceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class TaskService {

    private final TaskRepository tasks;
    private final ProspectRepository prospects;
    private final OpportunityRepository opportunities;
    private final ActivityRecorder activityRecorder;

    public TaskService(TaskRepository tasks, ProspectRepository prospects, OpportunityRepository opportunities,
                       ActivityRecorder activityRecorder) {
        this.tasks = tasks;
        this.prospects = prospects;
        this.opportunities = opportunities;
        this.activityRecorder = activityRecorder;
    }

    @Transactional(readOnly = true)
    public List<TaskDtos.TaskResponse> list(WorkspaceContext context, String status) {
        return tasks.findByWorkspaceIdOrderByDueAtAsc(context.workspaceId()).stream()
                .filter(task -> Text.blankToNull(status) == null || task.getStatus().name().equalsIgnoreCase(status))
                .sorted(Comparator.comparing(TaskEntity::getDueAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public TaskDtos.TaskResponse create(WorkspaceContext context, TaskDtos.SaveTaskRequest request, TaskSource source) {
        TaskEntity task = new TaskEntity();
        task.setWorkspaceId(context.workspaceId());
        task.setOwnerId(context.userId());
        task.setStatus(TaskStatus.OPEN);
        task.setSource(source == null ? TaskSource.MANUAL : source);
        apply(context, task, request);
        tasks.save(task);
        activityRecorder.record(context.workspaceId(), context.userId(), task.getProspectId(), task.getOpportunityId(),
                ActivityType.TASK, "Follow-up created", task.getTitle(), Instant.now());
        return toResponse(task);
    }

    @Transactional
    public TaskDtos.TaskResponse update(WorkspaceContext context, UUID id, TaskDtos.SaveTaskRequest request) {
        TaskEntity task = require(context.workspaceId(), id);
        apply(context, task, request);
        return toResponse(task);
    }

    @Transactional
    public TaskDtos.TaskResponse complete(WorkspaceContext context, UUID id) {
        TaskEntity task = require(context.workspaceId(), id);
        task.setStatus(TaskStatus.COMPLETED);
        task.setCompletedAt(Instant.now());
        activityRecorder.record(context.workspaceId(), context.userId(), task.getProspectId(), task.getOpportunityId(),
                ActivityType.TASK, "Follow-up completed", task.getTitle(), task.getCompletedAt());
        return toResponse(task);
    }

    @Transactional
    public void delete(WorkspaceContext context, UUID id) {
        tasks.delete(require(context.workspaceId(), id));
    }

    private void apply(WorkspaceContext context, TaskEntity task, TaskDtos.SaveTaskRequest request) {
        task.setTitle(request.title().trim());
        task.setNotes(Text.blankToNull(request.notes()));
        task.setDueAt(request.dueAt());
        if (request.prospectId() != null) {
            prospects.findByIdAndWorkspaceId(request.prospectId(), context.workspaceId())
                    .orElseThrow(() -> ApiException.badRequest("That prospect is not in this workspace."));
            task.setProspectId(request.prospectId());
        } else {
            task.setProspectId(null);
        }
        if (request.opportunityId() != null) {
            opportunities.findDetailed(request.opportunityId(), context.workspaceId())
                    .orElseThrow(() -> ApiException.badRequest("That opportunity is not in this workspace."));
            task.setOpportunityId(request.opportunityId());
        } else {
            task.setOpportunityId(null);
        }
    }

    private TaskEntity require(UUID workspaceId, UUID id) {
        return tasks.findByIdAndWorkspaceId(id, workspaceId)
                .orElseThrow(() -> ApiException.notFound("Task not found."));
    }

    private TaskDtos.TaskResponse toResponse(TaskEntity task) {
        ProspectEntity prospect = task.getProspectId() == null
                ? null
                : prospects.findById(task.getProspectId()).orElse(null);
        String opportunityName = null;
        if (task.getOpportunityId() != null) {
            opportunityName = opportunities.findById(task.getOpportunityId()).map(item -> item.getName()).orElse(null);
        }
        boolean overdue = task.getStatus() == TaskStatus.OPEN
                && task.getDueAt() != null
                && task.getDueAt().isBefore(Instant.now());
        return new TaskDtos.TaskResponse(
                task.getId(),
                task.getTitle(),
                task.getNotes(),
                task.getDueAt(),
                task.getStatus().name(),
                task.getSource().name(),
                task.getProspectId(),
                prospect == null ? null : prospect.displayName(),
                task.getOpportunityId(),
                opportunityName,
                task.getOwnerId(),
                task.getCompletedAt(),
                overdue);
    }
}
