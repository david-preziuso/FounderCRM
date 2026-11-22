package com.foundercrm.prospect;

import com.foundercrm.common.BaseEntity;
import com.foundercrm.company.CompanyEntity;
import com.foundercrm.domain.RelationshipStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.annotations.BatchSize;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "prospects")
public class ProspectEntity extends BaseEntity {

    @Column(name = "workspace_id", nullable = false)
    private UUID workspaceId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "company_id")
    private CompanyEntity company;

    @Column(name = "owner_id")
    private UUID ownerId;

    @Column(name = "first_name", nullable = false)
    private String firstName;

    @Column(name = "last_name", nullable = false)
    private String lastName;

    private String email;

    private String phone;

    @Column(name = "job_title")
    private String jobTitle;

    private String industry;

    private String website;

    private String location;

    @Column(name = "lead_source")
    private String leadSource;

    @Enumerated(EnumType.STRING)
    @Column(name = "relationship_status", nullable = false)
    private RelationshipStatus relationshipStatus;

    @Column(columnDefinition = "text")
    private String notes;

    @Column(nullable = false)
    private boolean archived;

    @Column(name = "last_contacted_at")
    private Instant lastContactedAt;

    @Column(name = "last_activity_at")
    private Instant lastActivityAt;

    @ElementCollection
    @CollectionTable(name = "prospect_tags", joinColumns = @JoinColumn(name = "prospect_id"))
    @Column(name = "tag", nullable = false)
    @BatchSize(size = 50)
    private Set<String> tags = new LinkedHashSet<>();

    public String displayName() {
        return (firstName + " " + lastName).trim();
    }
}
