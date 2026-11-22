package com.foundercrm.opportunity;

import com.foundercrm.activity.ActivityRecorder;
import com.foundercrm.auth.UserRepository;
import com.foundercrm.common.ApiException;
import com.foundercrm.common.Text;
import com.foundercrm.company.CompanyEntity;
import com.foundercrm.company.CompanyRepository;
import com.foundercrm.domain.ActivityType;
import com.foundercrm.domain.ClosedState;
import com.foundercrm.prospect.ProspectEntity;
import com.foundercrm.prospect.ProspectRepository;
import com.foundercrm.security.WorkspaceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class OpportunityService {

    private final OpportunityRepository opportunities;
    private final PipelineStageRepository stages;
    private final CompanyRepository companies;
    private final ProspectRepository prospects;
    private final UserRepository users;
    private final ActivityRecorder activityRecorder;

    public OpportunityService(OpportunityRepository opportunities, PipelineStageRepository stages,
                              CompanyRepository companies, ProspectRepository prospects, UserRepository users,
                              ActivityRecorder activityRecorder) {
        this.opportunities = opportunities;
        this.stages = stages;
        this.companies = companies;
        this.prospects = prospects;
        this.users = users;
        this.activityRecorder = activityRecorder;
    }

    @Transactional(readOnly = true)
    public OpportunityDtos.PipelineResponse board(WorkspaceContext context, String query, UUID ownerId) {
        List<OpportunityEntity> rows = opportunities.findBoard(context.workspaceId());
        String needle = Text.blankToNull(query) == null ? null : query.trim().toLowerCase(Locale.ROOT);
        List<OpportunityEntity> filtered = rows.stream()
                .filter(opportunity -> ownerId == null || ownerId.equals(opportunity.getOwnerId()))
                .filter(opportunity -> needle == null || matches(opportunity, needle))
                .toList();
        Map<UUID, String> names = ownerNames(filtered);
        List<OpportunityDtos.StageColumn> columns = new ArrayList<>();
        long openValue = 0;
        long openCount = 0;
        for (PipelineStageEntity stage : stages.findByWorkspaceIdOrderByPositionAsc(context.workspaceId())) {
            List<OpportunityDtos.OpportunityResponse> cards = filtered.stream()
                    .filter(opportunity -> opportunity.getStage().getId().equals(stage.getId()))
                    .sorted(Comparator.comparing(OpportunityEntity::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                    .map(opportunity -> toResponse(opportunity, names))
                    .toList();
            long columnValue = cards.stream().mapToLong(OpportunityDtos.OpportunityResponse::valueCents).sum();
            if (stage.getClosedState() == ClosedState.OPEN) {
                openValue += columnValue;
                openCount += cards.size();
            }
            columns.add(new OpportunityDtos.StageColumn(
                    stage.getId(),
                    stage.getName(),
                    stage.getPosition(),
                    stage.getProbability(),
                    stage.getClosedState().name(),
                    columnValue,
                    cards));
        }
        long won = filtered.stream()
                .filter(opportunity -> opportunity.getStage().getClosedState() == ClosedState.WON)
                .mapToLong(OpportunityEntity::getValueCents)
                .sum();
        return new OpportunityDtos.PipelineResponse(columns, openValue, openCount, won);
    }

    @Transactional(readOnly = true)
    public OpportunityDtos.OpportunityResponse get(WorkspaceContext context, UUID id) {
        OpportunityEntity opportunity = require(context.workspaceId(), id);
        return toResponse(opportunity, ownerNames(List.of(opportunity)));
    }

    @Transactional
    public OpportunityDtos.OpportunityResponse create(WorkspaceContext context, OpportunityDtos.SaveOpportunityRequest request) {
        OpportunityEntity opportunity = new OpportunityEntity();
        opportunity.setWorkspaceId(context.workspaceId());
        opportunity.setOwnerId(context.userId());
        apply(context, opportunity, request);
        opportunity.setLastActivityAt(Instant.now());
        opportunities.save(opportunity);
        activityRecorder.record(context.workspaceId(), context.userId(), firstProspect(opportunity), opportunity.getId(),
                ActivityType.SYSTEM, "Opportunity created", opportunity.getName(), Instant.now());
        return toResponse(reload(context.workspaceId(), opportunity.getId()), ownerNames(List.of(opportunity)));
    }

    @Transactional
    public OpportunityDtos.OpportunityResponse update(WorkspaceContext context, UUID id, OpportunityDtos.SaveOpportunityRequest request) {
        OpportunityEntity opportunity = require(context.workspaceId(), id);
        apply(context, opportunity, request);
        return toResponse(reload(context.workspaceId(), id), Map.of());
    }

    @Transactional
    public OpportunityDtos.OpportunityResponse changeStage(WorkspaceContext context, UUID id, UUID stageId) {
        OpportunityEntity opportunity = require(context.workspaceId(), id);
        PipelineStageEntity next = stages.findByIdAndWorkspaceId(stageId, context.workspaceId())
                .orElseThrow(() -> ApiException.badRequest("That stage is not in this workspace."));
        String previous = opportunity.getStage().getName();
        if (!next.getId().equals(opportunity.getStage().getId())) {
            opportunity.setStage(next);
            opportunity.setProbability(next.getProbability());
            activityRecorder.record(context.workspaceId(), context.userId(), firstProspect(opportunity), opportunity.getId(),
                    ActivityType.STAGE_CHANGE,
                    "Moved to " + next.getName(),
                    previous + " → " + next.getName(),
                    Instant.now());
        }
        return toResponse(reload(context.workspaceId(), id), ownerNames(List.of(opportunity)));
    }

    @Transactional
    public void delete(WorkspaceContext context, UUID id) {
        OpportunityEntity opportunity = require(context.workspaceId(), id);
        opportunities.delete(opportunity);
    }

    private void apply(WorkspaceContext context, OpportunityEntity opportunity, OpportunityDtos.SaveOpportunityRequest request) {
        PipelineStageEntity stage = stages.findByIdAndWorkspaceId(request.stageId(), context.workspaceId())
                .orElseThrow(() -> ApiException.badRequest("That stage is not in this workspace."));
        opportunity.setName(request.name().trim());
        opportunity.setStage(stage);
        opportunity.setValueCents(request.valueCents());
        opportunity.setExpectedCloseDate(request.expectedCloseDate());
        opportunity.setProbability(request.probability() == null ? stage.getProbability() : clamp(request.probability()));
        opportunity.setDescription(Text.blankToNull(request.description()));
        if (request.companyId() != null) {
            CompanyEntity company = companies.findByIdAndWorkspaceId(request.companyId(), context.workspaceId())
                    .orElseThrow(() -> ApiException.badRequest("That company is not in this workspace."));
            opportunity.setCompany(company);
        } else {
            opportunity.setCompany(null);
        }
        Set<ProspectEntity> linked = new LinkedHashSet<>();
        if (request.prospectIds() != null) {
            for (UUID prospectId : request.prospectIds()) {
                ProspectEntity prospect = prospects.findByIdAndWorkspaceId(prospectId, context.workspaceId())
                        .orElseThrow(() -> ApiException.badRequest("A selected prospect is not in this workspace."));
                linked.add(prospect);
                if (opportunity.getCompany() == null && prospect.getCompany() != null) {
                    opportunity.setCompany(prospect.getCompany());
                }
            }
        }
        opportunity.getProspects().clear();
        opportunity.getProspects().addAll(linked);
    }

    private boolean matches(OpportunityEntity opportunity, String needle) {
        if (opportunity.getName().toLowerCase(Locale.ROOT).contains(needle)) {
            return true;
        }
        if (opportunity.getCompany() != null && opportunity.getCompany().getName().toLowerCase(Locale.ROOT).contains(needle)) {
            return true;
        }
        return opportunity.getProspects().stream()
                .anyMatch(prospect -> prospect.displayName().toLowerCase(Locale.ROOT).contains(needle));
    }

    private OpportunityEntity require(UUID workspaceId, UUID id) {
        return opportunities.findDetailed(id, workspaceId)
                .orElseThrow(() -> ApiException.notFound("Opportunity not found."));
    }

    private OpportunityEntity reload(UUID workspaceId, UUID id) {
        return opportunities.findDetailed(id, workspaceId)
                .orElseThrow(() -> ApiException.notFound("Opportunity not found."));
    }

    private UUID firstProspect(OpportunityEntity opportunity) {
        return opportunity.getProspects().stream().findFirst().map(ProspectEntity::getId).orElse(null);
    }

    private int clamp(int probability) {
        return Math.max(0, Math.min(100, probability));
    }

    private Map<UUID, String> ownerNames(List<OpportunityEntity> rows) {
        Map<UUID, String> names = new HashMap<>();
        users.findAllById(rows.stream().map(OpportunityEntity::getOwnerId).filter(id -> id != null).distinct().toList())
                .forEach(user -> names.put(user.getId(), user.getFullName()));
        return names;
    }

    private OpportunityDtos.OpportunityResponse toResponse(OpportunityEntity opportunity, Map<UUID, String> names) {
        Instant last = opportunity.getLastActivityAt() == null ? opportunity.getCreatedAt() : opportunity.getLastActivityAt();
        boolean stale = opportunity.getStage().getClosedState() == ClosedState.OPEN
                && last != null
                && last.isBefore(Instant.now().minus(14, ChronoUnit.DAYS));
        List<OpportunityDtos.ProspectRef> people = opportunity.getProspects().stream()
                .map(prospect -> new OpportunityDtos.ProspectRef(prospect.getId(), prospect.displayName(), prospect.getEmail()))
                .sorted(Comparator.comparing(OpportunityDtos.ProspectRef::name))
                .toList();
        String ownerName = opportunity.getOwnerId() == null ? null : names.get(opportunity.getOwnerId());
        if (ownerName == null && opportunity.getOwnerId() != null) {
            ownerName = users.findById(opportunity.getOwnerId()).map(user -> user.getFullName()).orElse(null);
        }
        return new OpportunityDtos.OpportunityResponse(
                opportunity.getId(),
                opportunity.getName(),
                opportunity.getCompany() == null ? null : opportunity.getCompany().getId(),
                opportunity.getCompany() == null ? null : opportunity.getCompany().getName(),
                opportunity.getStage().getId(),
                opportunity.getStage().getName(),
                opportunity.getStage().getClosedState().name(),
                opportunity.getStage().getProbability(),
                opportunity.getValueCents(),
                opportunity.getExpectedCloseDate(),
                opportunity.getProbability() == null ? opportunity.getStage().getProbability() : opportunity.getProbability(),
                opportunity.getOwnerId(),
                ownerName,
                opportunity.getDescription(),
                opportunity.getLastActivityAt(),
                opportunity.getCreatedAt(),
                opportunity.getUpdatedAt(),
                stale,
                people);
    }
}
