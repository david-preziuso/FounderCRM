package com.foundercrm.activity;

import com.foundercrm.domain.ActivityType;
import com.foundercrm.opportunity.OpportunityRepository;
import com.foundercrm.prospect.ProspectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class ActivityRecorder {

    private final ActivityRepository activities;
    private final ProspectRepository prospects;
    private final OpportunityRepository opportunities;

    public ActivityRecorder(ActivityRepository activities, ProspectRepository prospects, OpportunityRepository opportunities) {
        this.activities = activities;
        this.prospects = prospects;
        this.opportunities = opportunities;
    }

    @Transactional
    public ActivityEntity record(UUID workspaceId, UUID actorId, UUID prospectId, UUID opportunityId,
                                 ActivityType type, String title, String body, Instant occurredAt) {
        ActivityEntity activity = new ActivityEntity();
        activity.setWorkspaceId(workspaceId);
        activity.setActorId(actorId);
        activity.setProspectId(prospectId);
        activity.setOpportunityId(opportunityId);
        activity.setType(type);
        activity.setTitle(title);
        activity.setBody(body);
        activity.setOccurredAt(occurredAt == null ? Instant.now() : occurredAt);
        activities.save(activity);
        if (prospectId != null) {
            prospects.findByIdAndWorkspaceId(prospectId, workspaceId).ifPresent(prospect -> {
                prospect.setLastActivityAt(activity.getOccurredAt());
                if (type == ActivityType.EMAIL || type == ActivityType.CALL || type == ActivityType.MEETING) {
                    prospect.setLastContactedAt(activity.getOccurredAt());
                }
            });
        }
        if (opportunityId != null) {
            opportunities.findById(opportunityId).ifPresent(opportunity -> {
                if (workspaceId.equals(opportunity.getWorkspaceId())) {
                    opportunity.setLastActivityAt(activity.getOccurredAt());
                }
            });
        }
        return activity;
    }
}
