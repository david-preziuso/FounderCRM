package com.foundercrm.email;

import com.foundercrm.common.BaseEntity;
import com.foundercrm.domain.ProviderType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(name = "email_threads")
public class EmailThreadEntity extends BaseEntity {

    @Column(name = "workspace_id", nullable = false)
    private UUID workspaceId;

    @Column(name = "prospect_id")
    private UUID prospectId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProviderType provider;

    @Column(name = "provider_thread_id")
    private String providerThreadId;

    @Column(nullable = false, length = 500)
    private String subject;

    @Column(columnDefinition = "text")
    private String snippet;

    @Column(name = "last_message_at")
    private Instant lastMessageAt;

    @Column(nullable = false)
    private boolean unanswered;
}
