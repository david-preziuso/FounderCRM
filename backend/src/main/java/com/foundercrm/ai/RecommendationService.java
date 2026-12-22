package com.foundercrm.ai;

import com.foundercrm.calendar.CalendarEventEntity;
import com.foundercrm.calendar.CalendarEventRepository;
import com.foundercrm.common.ApiException;
import com.foundercrm.common.Text;
import com.foundercrm.domain.ClosedState;
import com.foundercrm.domain.EmailDirection;
import com.foundercrm.domain.Priority;
import com.foundercrm.domain.RecommendationStatus;
import com.foundercrm.domain.RecommendationType;
import com.foundercrm.domain.TaskSource;
import com.foundercrm.email.EmailMessageEntity;
import com.foundercrm.email.EmailMessageRepository;
import com.foundercrm.email.EmailThreadEntity;
import com.foundercrm.email.EmailThreadRepository;
import com.foundercrm.notification.NotificationService;
import com.foundercrm.opportunity.OpportunityEntity;
import com.foundercrm.opportunity.OpportunityRepository;
import com.foundercrm.opportunity.OpportunityService;
import com.foundercrm.opportunity.PipelineStageEntity;
import com.foundercrm.opportunity.PipelineStageRepository;
import com.foundercrm.prospect.ProspectEntity;
import com.foundercrm.prospect.ProspectRepository;
import com.foundercrm.security.WorkspaceContext;
import com.foundercrm.task.TaskDtos;
import com.foundercrm.task.TaskService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class RecommendationService {

    private final RecommendationRepository recommendations;
    private final RecommendationDecisionRepository decisions;
    private final EmailThreadRepository threads;
    private final EmailMessageRepository messages;
    private final ProspectRepository prospects;
    private final OpportunityRepository opportunities;
    private final OpportunityService opportunityService;
    private final PipelineStageRepository stages;
    private final CalendarEventRepository events;
    private final TaskService tasks;
    private final NotificationService notifications;

    public RecommendationService(RecommendationRepository recommendations, RecommendationDecisionRepository decisions,
                                 EmailThreadRepository threads, EmailMessageRepository messages,
                                 ProspectRepository prospects, OpportunityRepository opportunities,
                                 OpportunityService opportunityService, PipelineStageRepository stages,
                                 CalendarEventRepository events, TaskService tasks, NotificationService notifications) {
        this.recommendations = recommendations;
        this.decisions = decisions;
        this.threads = threads;
        this.messages = messages;
        this.prospects = prospects;
        this.opportunities = opportunities;
        this.opportunityService = opportunityService;
        this.stages = stages;
        this.events = events;
        this.tasks = tasks;
        this.notifications = notifications;
    }

    @Transactional
    public RecommendationDtos.GenerateResult generate(WorkspaceContext context) {
        int created = generateForWorkspace(context.workspaceId(), context.userId());
        long pending = recommendations.countByWorkspaceIdAndStatus(context.workspaceId(), RecommendationStatus.PENDING);
        return new RecommendationDtos.GenerateResult(created, pending);
    }

    @Transactional
    public int generateForWorkspace(UUID workspaceId, UUID actorId) {
        int created = 0;
        Instant now = Instant.now();
        Map<UUID, ProspectEntity> people = new HashMap<>();
        prospects.findByWorkspaceIdAndArchivedFalse(workspaceId).forEach(prospect -> people.put(prospect.getId(), prospect));
        for (EmailThreadEntity thread : threads.findByWorkspaceIdOrderByLastMessageAtDesc(workspaceId)) {
            List<EmailMessageEntity> threadMessages = messages.findByThreadIdOrderBySentAtAsc(thread.getId());
            if (threadMessages.isEmpty()) {
                continue;
            }
            ProspectEntity prospect = thread.getProspectId() == null ? null : people.get(thread.getProspectId());
            EmailMessageEntity last = threadMessages.get(threadMessages.size() - 1);
            for (EmailMessageEntity message : threadMessages) {
                if (message.getDirection() != EmailDirection.INBOUND) {
                    continue;
                }
                if (message == last && prospect != null) {
                    String body = SignalDetector.currentText(message.getBodyText());
                    StageChange change = stageChange(workspaceId, prospect.getId(), thread, message);
                    if (change != null) {
                        created += remember(workspaceId, actorId, change.key(), RecommendationType.STAGE_UPDATE,
                                Priority.HIGH, "Move " + change.deal().getName() + " to " + change.stage().getName() + ".",
                                prospect.displayName() + " wrote something that looks like " + change.signal().label() + ".",
                                quote(body), prospect.getId(), change.deal().getId(), change.stage().getId(), null);
                    }
                    if (SignalDetector.requestsMeeting(body)) {
                        created += remember(workspaceId, actorId, "meeting-request:" + message.getId(),
                                RecommendationType.FOLLOW_UP, Priority.HIGH, "Confirm a meeting time with " + prospect.displayName() + ".",
                                "They requested a meeting. Agree on a time before moving the deal.",
                                quote(body), prospect.getId(), null, null, now.plus(1, ChronoUnit.DAYS));
                    }
                }
                FollowUpDateParser.parse(message.getBodyText(), message.getSentAt()).ifPresent(hint -> {
                    if (prospect == null) {
                        return;
                    }
                    if (hint.ambiguous()) {
                        remember(workspaceId, actorId, "clarify:" + message.getId(),
                                RecommendationType.CLARIFY_DATE, Priority.MEDIUM,
                                "Clarify the timing with " + prospect.displayName() + ".",
                                "The message mentions " + hint.phrase() + ". Pick a date rather than guessing one.",
                                quote(message.getBodyText()), prospect.getId(), null, null, null);
                    } else {
                        remember(workspaceId, actorId, "followup:" + message.getId(),
                                RecommendationType.CREATE_TASK, Priority.HIGH,
                                "Create a follow-up with " + prospect.displayName() + ".",
                                "They asked to reconnect " + hint.phrase() + " after this message.",
                                quote(message.getBodyText()), prospect.getId(), null, null, hint.dueAt());
                    }
                });
            }
            if (prospect == null) {
                continue;
            }
            if (last.getDirection() == EmailDirection.INBOUND && !SignalDetector.requestsMeeting(last.getBodyText())
                    && last.getSentAt().isBefore(now.minus(2, ChronoUnit.HOURS))) {
                boolean soft = last.getBodyText() != null && last.getBodyText().toLowerCase().contains("for now");
                created += remember(workspaceId, actorId, "reply:" + thread.getId(),
                        RecommendationType.FOLLOW_UP, soft ? Priority.LOW : Priority.HIGH,
                        "Follow up with " + prospect.displayName() + companySuffix(prospect) + ".",
                        soft
                                ? "The latest message asked to pause. A light check-in is enough."
                                : "The latest message is inbound and has not been answered.",
                        quote(last.getBodyText()), prospect.getId(), null, null, now.plus(1, ChronoUnit.DAYS));
            } else if (last.getDirection() == EmailDirection.OUTBOUND && last.getSentAt().isBefore(now.minus(7, ChronoUnit.DAYS))) {
                created += remember(workspaceId, actorId, "noreply:" + thread.getId(),
                        RecommendationType.FOLLOW_UP, Priority.MEDIUM,
                        "No reply from " + prospect.displayName() + companySuffix(prospect) + ".",
                        "The last message in this thread went out more than a week ago.",
                        quote(last.getBodyText()), prospect.getId(), null, null, now.plus(1, ChronoUnit.DAYS));
            }
        }
        for (OpportunityEntity opportunity : opportunities.findBoard(workspaceId)) {
            if (opportunity.getStage().getClosedState() != ClosedState.OPEN) {
                continue;
            }
            Instant lastActivity = opportunity.getLastActivityAt() == null ? opportunity.getCreatedAt() : opportunity.getLastActivityAt();
            if (lastActivity != null && lastActivity.isBefore(now.minus(14, ChronoUnit.DAYS))) {
                UUID prospectId = opportunity.getProspects().stream().findFirst().map(ProspectEntity::getId).orElse(null);
                created += remember(workspaceId, actorId, "stale:" + opportunity.getId(),
                        RecommendationType.REVIEW_STALE, Priority.MEDIUM,
                        "Review " + opportunity.getName() + ".",
                        "This open opportunity has had no activity for at least 14 days.",
                        null, prospectId, opportunity.getId(), null, now);
            }
        }
        List<CalendarEventEntity> upcoming = events.findByWorkspaceIdAndStartsAtBetweenOrderByStartsAtAsc(
                workspaceId, now.minus(1, ChronoUnit.HOURS), now.plus(7, ChronoUnit.DAYS));
        for (CalendarEventEntity event : upcoming) {
            boolean soon = event.getStartsAt().isBefore(now.plus(48, ChronoUnit.HOURS));
            created += remember(workspaceId, actorId, "prep:" + event.getId(),
                    RecommendationType.PREPARE_MEETING, soon ? Priority.HIGH : Priority.MEDIUM,
                    "Prepare for " + event.getTitle() + ".",
                    "This meeting is on the calendar.",
                    null, event.getProspectId(), event.getOpportunityId(), null,
                    event.getStartsAt().minus(2, ChronoUnit.HOURS));
        }
        return created;
    }

    @Transactional(readOnly = true)
    public List<RecommendationDtos.RecommendationResponse> list(WorkspaceContext context, String status) {
        List<RecommendationEntity> rows = Text.blankToNull(status) == null
                ? recommendations.findByWorkspaceIdOrderByCreatedAtDesc(context.workspaceId())
                : recommendations.findByWorkspaceIdAndStatusOrderByCreatedAtDesc(context.workspaceId(), parseStatus(status));
        return rows.stream()
                .sorted(priorityOrder())
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RecommendationDtos.RecommendationResponse> pendingForProspect(UUID workspaceId, UUID prospectId) {
        return recommendations.findByWorkspaceIdAndProspectIdOrderByCreatedAtDesc(workspaceId, prospectId).stream()
                .filter(recommendation -> recommendation.getStatus() == RecommendationStatus.PENDING)
                .sorted(priorityOrder())
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public RecommendationDtos.RecommendationResponse accept(WorkspaceContext context, UUID id, Instant dueAt) {
        RecommendationEntity recommendation = requirePending(context, id);
        switch (recommendation.getType()) {
            case STAGE_UPDATE -> {
                if (recommendation.getOpportunityId() == null || recommendation.getSuggestedStageId() == null) {
                    throw ApiException.badRequest("This suggestion no longer has a stage to apply.");
                }
                if (!stillSupported(context.workspaceId(), recommendation)) {
                    throw ApiException.conflict("The latest message or deal no longer supports this change. Refresh suggestions.");
                }
                opportunityService.changeStage(context, recommendation.getOpportunityId(), recommendation.getSuggestedStageId());
            }
            case CLARIFY_DATE -> {
                if (dueAt == null) {
                    throw ApiException.badRequest("Pick a date for this follow-up. The conversation did not include a specific deadline.");
                }
                createTask(context, recommendation, dueAt);
            }
            case FOLLOW_UP, CREATE_TASK, PREPARE_MEETING, REVIEW_STALE, DRAFT_EMAIL ->
                    createTask(context, recommendation, dueAt != null ? dueAt : recommendation.getSuggestedDueAt());
            default -> throw ApiException.badRequest("That recommendation cannot be accepted.");
        }
        return decide(context, recommendation, RecommendationStatus.ACCEPTED, "ACCEPTED");
    }

    @Transactional
    public RecommendationDtos.RecommendationResponse dismiss(WorkspaceContext context, UUID id) {
        RecommendationEntity recommendation = requirePending(context, id);
        return decide(context, recommendation, RecommendationStatus.DISMISSED, "DISMISSED");
    }

    @Transactional
    public RecommendationDtos.RecommendationResponse complete(WorkspaceContext context, UUID id) {
        RecommendationEntity recommendation = require(context, id);
        if (recommendation.getStatus() == RecommendationStatus.DISMISSED) {
            throw ApiException.conflict("That recommendation was dismissed.");
        }
        return decide(context, recommendation, RecommendationStatus.COMPLETED, "COMPLETED");
    }

    private void createTask(WorkspaceContext context, RecommendationEntity recommendation, Instant dueAt) {
        Instant due = dueAt == null ? Instant.now().plus(2, ChronoUnit.DAYS) : dueAt;
        String notes = recommendation.getExplanation();
        if (recommendation.getEvidence() != null) {
            notes = notes + "\n\nEvidence: \"" + recommendation.getEvidence() + "\"";
        }
        tasks.create(context, new TaskDtos.SaveTaskRequest(
                Text.clip(recommendation.getTitle(), 240),
                notes,
                due,
                recommendation.getProspectId(),
                recommendation.getOpportunityId()
        ), TaskSource.AI);
    }

    private RecommendationDtos.RecommendationResponse decide(WorkspaceContext context, RecommendationEntity recommendation,
                                                             RecommendationStatus status, String decision) {
        recommendation.setStatus(status);
        RecommendationDecisionEntity row = new RecommendationDecisionEntity();
        row.setRecommendationId(recommendation.getId());
        row.setWorkspaceId(context.workspaceId());
        row.setUserId(context.userId());
        row.setDecision(decision);
        decisions.save(row);
        return toResponse(recommendation);
    }

    private RecommendationEntity requirePending(WorkspaceContext context, UUID id) {
        RecommendationEntity recommendation = require(context, id);
        if (recommendation.getStatus() == RecommendationStatus.DISMISSED) {
            throw ApiException.conflict("That recommendation was dismissed.");
        }
        if (recommendation.getStatus() != RecommendationStatus.PENDING) {
            throw ApiException.conflict("That recommendation was already handled.");
        }
        return recommendation;
    }

    private RecommendationEntity require(WorkspaceContext context, UUID id) {
        return recommendations.findByIdAndWorkspaceId(id, context.workspaceId())
                .orElseThrow(() -> ApiException.notFound("Recommendation not found."));
    }

    private int remember(UUID workspaceId, UUID actorId, String dedupeKey, RecommendationType type, Priority priority,
                         String title, String explanation, String evidence, UUID prospectId, UUID opportunityId,
                         UUID stageId, Instant dueAt) {
        if (recommendations.findByWorkspaceIdAndDedupeKey(workspaceId, dedupeKey).isPresent()) {
            return 0;
        }
        RecommendationEntity recommendation = new RecommendationEntity();
        recommendation.setWorkspaceId(workspaceId);
        recommendation.setType(type);
        recommendation.setStatus(RecommendationStatus.PENDING);
        recommendation.setPriority(priority);
        recommendation.setTitle(Text.clip(title, 250));
        recommendation.setExplanation(explanation);
        recommendation.setEvidence(evidence);
        recommendation.setProspectId(prospectId);
        recommendation.setOpportunityId(opportunityId);
        recommendation.setSuggestedStageId(stageId);
        recommendation.setSuggestedDueAt(dueAt);
        recommendation.setDedupeKey(dedupeKey);
        recommendations.save(recommendation);
        if (priority == Priority.HIGH && actorId != null) {
            notifications.notify(workspaceId, actorId, recommendation.getTitle(), recommendation.getExplanation());
        }
        return 1;
    }

    private record StageChange(OpportunityEntity deal, PipelineStageEntity stage,
                               SignalDetector.StageSignal signal, String key) {}

    private StageChange stageChange(UUID workspaceId, UUID prospectId, EmailThreadEntity thread, EmailMessageEntity message) {
        var signal = SignalDetector.detect(message.getBodyText()).orElse(null);
        if (signal == null) return null;
        var deal = DealMatcher.match(opportunities.findByWorkspaceAndProspect(workspaceId, prospectId),
                thread.getSubject(), message.getBodyText()).orElse(null);
        if (deal == null) return null;
        var stage = stages.findByWorkspaceIdAndNameIgnoreCase(workspaceId, signal.stageName()).orElse(null);
        if (stage == null || (stage.getClosedState() != ClosedState.LOST
                && stage.getPosition() <= deal.getStage().getPosition())) return null;
        return new StageChange(deal, stage, signal, "stage:" + message.getId() + ":" + deal.getId() + ":" + stage.getId());
    }

    private boolean stillSupported(UUID workspaceId, RecommendationEntity recommendation) {
        UUID prospectId = recommendation.getProspectId();
        if (prospectId == null) return false;
        for (var thread : threads.findByWorkspaceIdAndProspectIdOrderByLastMessageAtDesc(workspaceId, prospectId)) {
            var history = messages.findByThreadIdOrderBySentAtAsc(thread.getId());
            if (history.isEmpty() || history.getLast().getDirection() != EmailDirection.INBOUND) continue;
            var change = stageChange(workspaceId, prospectId, thread, history.getLast());
            if (change != null && change.key().equals(recommendation.getDedupeKey())) return true;
        }
        return false;
    }

    private String companySuffix(ProspectEntity prospect) {
        if (prospect.getCompany() == null) {
            return "";
        }
        return " at " + prospect.getCompany().getName();
    }

    private String quote(String body) {
        return Text.clip(body, 220);
    }

    private RecommendationStatus parseStatus(String status) {
        try {
            return RecommendationStatus.valueOf(status.trim().toUpperCase());
        } catch (Exception exception) {
            throw ApiException.badRequest("Status must be PENDING, ACCEPTED, DISMISSED, or COMPLETED.");
        }
    }

    private Comparator<RecommendationEntity> priorityOrder() {
        return Comparator.comparingInt((RecommendationEntity recommendation) -> switch (recommendation.getPriority()) {
            case HIGH -> 0;
            case MEDIUM -> 1;
            case LOW -> 2;
        }).thenComparing(RecommendationEntity::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()));
    }

    private RecommendationDtos.RecommendationResponse toResponse(RecommendationEntity recommendation) {
        ProspectEntity prospect = recommendation.getProspectId() == null
                ? null
                : prospects.findById(recommendation.getProspectId()).orElse(null);
        OpportunityEntity opportunity = recommendation.getOpportunityId() == null
                ? null
                : opportunities.findById(recommendation.getOpportunityId()).orElse(null);
        PipelineStageEntity stage = recommendation.getSuggestedStageId() == null
                ? null
                : stages.findById(recommendation.getSuggestedStageId()).orElse(null);
        return new RecommendationDtos.RecommendationResponse(
                recommendation.getId(),
                recommendation.getType().name(),
                recommendation.getStatus().name(),
                recommendation.getPriority().name(),
                recommendation.getTitle(),
                recommendation.getExplanation(),
                recommendation.getEvidence(),
                recommendation.getProspectId(),
                prospect == null ? null : prospect.displayName(),
                prospect != null && prospect.getCompany() != null ? prospect.getCompany().getName()
                        : opportunity != null && opportunity.getCompany() != null ? opportunity.getCompany().getName() : null,
                recommendation.getOpportunityId(),
                opportunity == null ? null : opportunity.getName(),
                recommendation.getSuggestedStageId(),
                stage == null ? null : stage.getName(),
                recommendation.getSuggestedDueAt(),
                recommendation.getCreatedAt());
    }
}
