package com.foundercrm.opportunity;

import com.foundercrm.common.BaseEntity;
import com.foundercrm.company.CompanyEntity;
import com.foundercrm.prospect.ProspectEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "opportunities")
public class OpportunityEntity extends BaseEntity {

    @Column(name = "workspace_id", nullable = false)
    private UUID workspaceId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id")
    private CompanyEntity company;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    private PipelineStageEntity stage;

    @Column(name = "owner_id")
    private UUID ownerId;

    @Column(nullable = false)
    private String name;

    @Column(name = "value_cents", nullable = false)
    private long valueCents;

    @Column(name = "expected_close_date")
    private LocalDate expectedCloseDate;

    private Integer probability;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "last_activity_at")
    private Instant lastActivityAt;

    @ManyToMany
    @JoinTable(
            name = "opportunity_prospects",
            joinColumns = @JoinColumn(name = "opportunity_id"),
            inverseJoinColumns = @JoinColumn(name = "prospect_id"))
    private Set<ProspectEntity> prospects = new LinkedHashSet<>();
}
