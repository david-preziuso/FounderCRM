package com.foundercrm.calendar;

import com.fasterxml.jackson.databind.JsonNode;
import com.foundercrm.activity.ActivityRecorder;
import com.foundercrm.common.ApiException;
import com.foundercrm.common.Text;
import com.foundercrm.domain.ActivityType;
import com.foundercrm.domain.ConnectionStatus;
import com.foundercrm.domain.ProviderType;
import com.foundercrm.integration.GoogleTokenService;
import com.foundercrm.integration.IntegrationException;
import com.foundercrm.integration.SyncStateEntity;
import com.foundercrm.integration.SyncStateRepository;
import com.foundercrm.opportunity.OpportunityRepository;
import com.foundercrm.prospect.ProspectEntity;
import com.foundercrm.prospect.ProspectRepository;
import com.foundercrm.security.WorkspaceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class CalendarService {

    private final CalendarEventRepository events;
    private final CalendarConnectionRepository connections;
    private final ProspectRepository prospects;
    private final OpportunityRepository opportunities;
    private final RemoteCalendar remoteCalendar;
    private final GoogleTokenService tokens;
    private final SyncStateRepository syncStates;
    private final ActivityRecorder activities;

    public CalendarService(CalendarEventRepository events, CalendarConnectionRepository connections, ProspectRepository prospects,
                           OpportunityRepository opportunities, RemoteCalendar remoteCalendar, GoogleTokenService tokens,
                           SyncStateRepository syncStates, ActivityRecorder activities) {
        this.events = events;
        this.connections = connections;
        this.prospects = prospects;
        this.opportunities = opportunities;
        this.remoteCalendar = remoteCalendar;
        this.tokens = tokens;
        this.syncStates = syncStates;
        this.activities = activities;
    }

    @Transactional(readOnly = true)
    public List<CalendarDtos.EventResponse> list(WorkspaceContext context, Instant from, Instant to) {
        Instant start = from == null ? Instant.now().minus(1, ChronoUnit.DAYS) : from;
        Instant end = to == null ? Instant.now().plus(30, ChronoUnit.DAYS) : to;
        return events.findByWorkspaceIdAndStartsAtBetweenOrderByStartsAtAsc(context.workspaceId(), start, end).stream()
                .map(event -> toResponse(context, event))
                .toList();
    }

    @Transactional
    public CalendarDtos.EventResponse create(WorkspaceContext context, CalendarDtos.SaveEventRequest request) {
        if (!request.confirm()) {
            throw ApiException.badRequest("Confirm before adding this meeting.");
        }
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw ApiException.badRequest("The meeting end must be after the start.");
        }
        if (request.prospectId() != null) {
            prospects.findByIdAndWorkspaceId(request.prospectId(), context.workspaceId())
                    .orElseThrow(() -> ApiException.badRequest("That prospect is not in this workspace."));
        }
        if (request.opportunityId() != null) {
            opportunities.findDetailed(request.opportunityId(), context.workspaceId())
                    .orElseThrow(() -> ApiException.badRequest("That opportunity is not in this workspace."));
        }
        CalendarEventEntity event = new CalendarEventEntity();
        event.setWorkspaceId(context.workspaceId());
        event.setTitle(request.title().trim());
        event.setDescription(Text.blankToNull(request.description()));
        event.setLocation(Text.blankToNull(request.location()));
        event.setStartsAt(request.startsAt());
        event.setEndsAt(request.endsAt());
        event.setProspectId(request.prospectId());
        event.setOpportunityId(request.opportunityId());
        event.setProvider(ProviderType.MOCK);
        event.setExternalSync(false);
        CalendarConnectionEntity google = google(context.workspaceId());
        if (google != null && google.getStatus() == ConnectionStatus.CONNECTED) {
            try {
                RemoteCalendar.RemoteEvent created = remoteCalendar.create(accessToken(google), new RemoteCalendar.RemoteEvent(
                        null, event.getTitle(), event.getDescription(), event.getStartsAt(), event.getEndsAt()));
                event.setProvider(ProviderType.GOOGLE_CALENDAR);
                event.setProviderEventId(created.providerEventId());
                event.setExternalSync(true);
            } catch (IntegrationException exception) {
                markFailure(google, exception);
                throw ApiException.unavailable(exception.isUnauthorized()
                        ? "Google Calendar authorization expired. The meeting was not created."
                        : "Google Calendar rejected the meeting. It was not saved.");
            }
        }
        events.save(event);
        activities.record(context.workspaceId(), context.userId(), event.getProspectId(), event.getOpportunityId(),
                ActivityType.MEETING, "Meeting scheduled", event.getTitle(), Instant.now());
        return toResponse(context, event);
    }

    @Transactional
    public CalendarDtos.SyncResponse sync(WorkspaceContext context) {
        CalendarConnectionEntity google = google(context.workspaceId());
        if (google == null || google.getStatus() != ConnectionStatus.CONNECTED) {
            return touch(context.workspaceId(), "DEMO", "Demo meetings are stored in FounderCRM. Connect Google Calendar to read a real calendar.", false);
        }
        try {
            Instant start = Instant.now().minus(1, ChronoUnit.DAYS);
            Instant end = Instant.now().plus(30, ChronoUnit.DAYS);
            List<RemoteCalendar.RemoteEvent> remote = remoteCalendar.list(accessToken(google), start, end);
            int stored = 0;
            for (RemoteCalendar.RemoteEvent item : remote) {
                if (item.providerEventId() != null && events.findByWorkspaceIdAndProviderEventId(context.workspaceId(), item.providerEventId()).isPresent()) {
                    continue;
                }
                CalendarEventEntity event = new CalendarEventEntity();
                event.setWorkspaceId(context.workspaceId());
                event.setProvider(ProviderType.GOOGLE_CALENDAR);
                event.setProviderEventId(item.providerEventId());
                event.setTitle(Text.clip(item.title(), 240));
                event.setDescription(item.description());
                event.setStartsAt(item.startsAt());
                event.setEndsAt(item.endsAt());
                event.setExternalSync(true);
                events.save(event);
                stored++;
            }
            google.setStatus(ConnectionStatus.CONNECTED);
            google.setLastError(null);
            return touch(context.workspaceId(), "OK", "Imported " + stored + " new calendar event" + (stored == 1 ? "" : "s") + ".", true);
        } catch (IntegrationException exception) {
            markFailure(google, exception);
            return touch(context.workspaceId(), exception.isUnauthorized() ? "EXPIRED" : "ERROR",
                    exception.isUnauthorized() ? "Google Calendar authorization expired. Reconnect the account." : "Calendar sync failed.", false);
        }
    }

    @Transactional(readOnly = true)
    public CalendarDtos.ConnectionView connection(WorkspaceContext context) {
        CalendarConnectionEntity google = google(context.workspaceId());
        if (google != null && google.getStatus() != ConnectionStatus.DISCONNECTED) {
            return new CalendarDtos.ConnectionView(google.getProvider().name(), google.getStatus().name(), google.getAccountEmail(), google.getLastError());
        }
        CalendarConnectionEntity mock = connections.findByWorkspaceIdAndProvider(context.workspaceId(), ProviderType.MOCK).orElse(null);
        if (mock != null) {
            return new CalendarDtos.ConnectionView("MOCK", mock.getStatus().name(), mock.getAccountEmail(), null);
        }
        return new CalendarDtos.ConnectionView("NONE", "DISCONNECTED", null, null);
    }

    @Transactional
    public void disconnect(WorkspaceContext context) {
        connections.findByWorkspaceIdAndProvider(context.workspaceId(), ProviderType.GOOGLE_CALENDAR).ifPresent(connection -> {
            connection.setStatus(ConnectionStatus.DISCONNECTED);
            connection.setAccessTokenEnc(null);
            connection.setRefreshTokenEnc(null);
        });
    }

    private CalendarDtos.EventResponse toResponse(WorkspaceContext context, CalendarEventEntity event) {
        ProspectEntity prospect = event.getProspectId() == null ? null
                : prospects.findByIdAndWorkspaceId(event.getProspectId(), context.workspaceId()).orElse(null);
        return new CalendarDtos.EventResponse(
                event.getId(),
                event.getTitle(),
                event.getDescription(),
                event.getLocation(),
                event.getStartsAt(),
                event.getEndsAt(),
                event.getProspectId(),
                prospect == null ? null : prospect.displayName(),
                event.getOpportunityId(),
                event.isExternalSync(),
                event.getProvider().name());
    }

    private CalendarConnectionEntity google(java.util.UUID workspaceId) {
        return connections.findByWorkspaceIdAndProvider(workspaceId, ProviderType.GOOGLE_CALENDAR).orElse(null);
    }

    private String accessToken(CalendarConnectionEntity connection) {
        if (connection.getTokenExpiresAt() == null || connection.getTokenExpiresAt().isAfter(Instant.now().plusSeconds(30))) {
            String current = tokens.decrypt(connection.getAccessTokenEnc());
            if (current != null) {
                return current;
            }
        }
        String refresh = tokens.decrypt(connection.getRefreshTokenEnc());
        if (refresh == null) {
            throw new IntegrationException(401, true, "Missing refresh token.");
        }
        JsonNode token = tokens.refresh(refresh);
        String access = token.path("access_token").asText(null);
        if (access == null) {
            throw new IntegrationException(401, true, "Google did not return an access token.");
        }
        connection.setAccessTokenEnc(tokens.encrypt(access));
        connection.setTokenExpiresAt(tokens.expiry(token));
        return access;
    }

    private void markFailure(CalendarConnectionEntity connection, IntegrationException exception) {
        connection.setStatus(exception.isUnauthorized() ? ConnectionStatus.EXPIRED : ConnectionStatus.ERROR);
        connection.setLastError(Text.clip(exception.getMessage(), 240));
    }

    private CalendarDtos.SyncResponse touch(java.util.UUID workspaceId, String status, String message, boolean external) {
        SyncStateEntity state = syncStates.findByWorkspaceIdAndProvider(workspaceId, "GOOGLE_CALENDAR").orElseGet(() -> {
            SyncStateEntity created = new SyncStateEntity();
            created.setWorkspaceId(workspaceId);
            created.setProvider("GOOGLE_CALENDAR");
            return created;
        });
        state.setStatus(status);
        state.setMessage(Text.clip(message, 240));
        state.setLastSyncedAt(Instant.now());
        syncStates.save(state);
        return new CalendarDtos.SyncResponse(status, message, state.getLastSyncedAt(), external);
    }
}
