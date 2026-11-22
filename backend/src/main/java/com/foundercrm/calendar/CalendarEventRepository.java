package com.foundercrm.calendar;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CalendarEventRepository extends JpaRepository<CalendarEventEntity, UUID> {

    Optional<CalendarEventEntity> findByIdAndWorkspaceId(UUID id, UUID workspaceId);

    List<CalendarEventEntity> findByWorkspaceIdAndStartsAtBetweenOrderByStartsAtAsc(UUID workspaceId, Instant start, Instant end);

    List<CalendarEventEntity> findByWorkspaceIdAndProspectIdOrderByStartsAtAsc(UUID workspaceId, UUID prospectId);

    Optional<CalendarEventEntity> findByWorkspaceIdAndProviderEventId(UUID workspaceId, String providerEventId);

    long countByWorkspaceIdAndStartsAtBetween(UUID workspaceId, Instant start, Instant end);
}
