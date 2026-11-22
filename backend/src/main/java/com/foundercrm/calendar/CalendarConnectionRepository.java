package com.foundercrm.calendar;

import com.foundercrm.domain.ProviderType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CalendarConnectionRepository extends JpaRepository<CalendarConnectionEntity, UUID> {

    List<CalendarConnectionEntity> findByWorkspaceId(UUID workspaceId);

    Optional<CalendarConnectionEntity> findByWorkspaceIdAndProvider(UUID workspaceId, ProviderType provider);
}
