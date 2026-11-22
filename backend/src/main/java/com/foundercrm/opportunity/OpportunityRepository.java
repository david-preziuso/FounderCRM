package com.foundercrm.opportunity;

import com.foundercrm.domain.ClosedState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OpportunityRepository extends JpaRepository<OpportunityEntity, UUID> {

    @Query("""
            select distinct o from OpportunityEntity o
            left join fetch o.stage
            left join fetch o.company
            left join fetch o.prospects
            where o.workspaceId = :workspaceId
            """)
    List<OpportunityEntity> findBoard(UUID workspaceId);

    @Query("""
            select distinct o from OpportunityEntity o
            left join fetch o.stage
            left join fetch o.company
            left join fetch o.prospects
            where o.id = :id and o.workspaceId = :workspaceId
            """)
    Optional<OpportunityEntity> findDetailed(UUID id, UUID workspaceId);

    @Query("""
            select distinct o from OpportunityEntity o
            join o.prospects p
            where o.workspaceId = :workspaceId and p.id = :prospectId
            """)
    List<OpportunityEntity> findByWorkspaceAndProspect(UUID workspaceId, UUID prospectId);

    long countByWorkspaceIdAndStageClosedState(UUID workspaceId, ClosedState closedState);

    @Query("""
            select coalesce(sum(o.valueCents), 0) from OpportunityEntity o
            where o.workspaceId = :workspaceId and o.stage.closedState = :closedState
            """)
    long sumValue(UUID workspaceId, ClosedState closedState);
}
