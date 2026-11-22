package com.foundercrm.dashboard;

import com.foundercrm.activity.ActivityEntity;
import com.foundercrm.activity.ActivityRepository;
import com.foundercrm.ai.RecommendationDtos;
import com.foundercrm.ai.RecommendationService;
import com.foundercrm.auth.UserRepository;
import com.foundercrm.calendar.CalendarEventRepository;
import com.foundercrm.domain.ClosedState;
import com.foundercrm.domain.TaskStatus;
import com.foundercrm.opportunity.OpportunityDtos;
import com.foundercrm.opportunity.OpportunityService;
import com.foundercrm.prospect.ProspectRepository;
import com.foundercrm.security.WorkspaceContext;
import com.foundercrm.task.TaskEntity;
import com.foundercrm.task.TaskRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class DashboardService {

    private final RecommendationService recommendations;
    private final ProspectRepository prospects;
    private final OpportunityService opportunities;
    private final TaskRepository tasks;
    private final CalendarEventRepository events;
    private final ActivityRepository activities;
    private final UserRepository users;

    public DashboardService(RecommendationService recommendations, ProspectRepository prospects, OpportunityService opportunities,
                            TaskRepository tasks, CalendarEventRepository events, ActivityRepository activities, UserRepository users) {
        this.recommendations = recommendations;
        this.prospects = prospects;
        this.opportunities = opportunities;
        this.tasks = tasks;
        this.events = events;
        this.activities = activities;
        this.users = users;
    }

    @Transactional
    public DashboardResponse load(WorkspaceContext context) {
        recommendations.generate(context);
        OpportunityDtos.PipelineResponse board = opportunities.board(context, null, null);
        Instant now = Instant.now();
        long overdue = tasks.countByWorkspaceIdAndStatusAndDueAtBefore(context.workspaceId(), TaskStatus.OPEN, now);
        long meetings = events.countByWorkspaceIdAndStartsAtBetween(context.workspaceId(), now, now.plus(7, ChronoUnit.DAYS));
        List<RecommendationDtos.RecommendationResponse> briefing = recommendations.list(context, "PENDING").stream().limit(8).toList();
        List<StageStat> pipeline = board.stages().stream()
                .map(stage -> new StageStat(stage.name(), stage.closedState(), stage.opportunities().size(), stage.totalValueCents()))
                .toList();
        List<ActivityItem> recent = activities.findTop30ByWorkspaceIdOrderByOccurredAtDesc(context.workspaceId()).stream()
                .limit(12)
                .map(activity -> new ActivityItem(activity.getId().toString(), activity.getType().name(), activity.getTitle(), activity.getBody(), activity.getOccurredAt(), activity.getProspectId()))
                .toList();
        List<ScheduleItem> schedule = schedule(context, now);
        String name = users.findById(context.userId()).map(user -> user.getFullName().split(" ")[0]).orElse("there");
        DashboardResponse.Kpis kpis = new DashboardResponse.Kpis(
                prospects.countByWorkspaceIdAndArchivedFalse(context.workspaceId()),
                board.openCount(),
                board.totalPipelineValueCents(),
                board.wonRevenueCents(),
                overdue,
                meetings);
        return new DashboardResponse(name, briefing, kpis, pipeline, recent, schedule);
    }

    private List<ScheduleItem> schedule(WorkspaceContext context, Instant now) {
        List<ScheduleItem> items = new ArrayList<>();
        for (TaskEntity task : tasks.findByWorkspaceIdOrderByDueAtAsc(context.workspaceId())) {
            if (task.getStatus() != TaskStatus.OPEN || task.getDueAt() == null) {
                continue;
            }
            if (task.getDueAt().isBefore(now.plus(7, ChronoUnit.DAYS))) {
                items.add(new ScheduleItem("TASK", task.getId(), task.getTitle(), task.getDueAt(), task.getDueAt().isBefore(now), task.getProspectId()));
            }
        }
        events.findByWorkspaceIdAndStartsAtBetweenOrderByStartsAtAsc(context.workspaceId(), now.minus(1, ChronoUnit.HOURS), now.plus(7, ChronoUnit.DAYS))
                .forEach(event -> items.add(new ScheduleItem("MEETING", event.getId(), event.getTitle(), event.getStartsAt(), false, event.getProspectId())));
        items.sort(Comparator.comparing(ScheduleItem::at));
        return items;
    }

    public record DashboardResponse(
            String greetingName,
            List<RecommendationDtos.RecommendationResponse> briefing,
            Kpis kpis,
            List<StageStat> pipeline,
            List<ActivityItem> recentActivity,
            List<ScheduleItem> schedule
    ) {
        public record Kpis(long activeProspects, long openOpportunities, long pipelineValueCents, long wonRevenueCents,
                           long overdueFollowUps, long upcomingMeetings) {
        }
    }

    public record StageStat(String name, String closedState, int count, long valueCents) {
    }

    public record ActivityItem(String id, String type, String title, String body, Instant occurredAt, java.util.UUID prospectId) {
    }

    public record ScheduleItem(String kind, java.util.UUID id, String title, Instant at, boolean overdue, java.util.UUID prospectId) {
    }
}
