package com.foundercrm.email;

import com.foundercrm.common.BaseEntity;
import com.foundercrm.domain.DeliveryState;
import com.foundercrm.domain.EmailDirection;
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
@Table(name = "email_messages")
public class EmailMessageEntity extends BaseEntity {

    @Column(name = "thread_id", nullable = false)
    private UUID threadId;

    @Column(name = "workspace_id", nullable = false)
    private UUID workspaceId;

    @Column(name = "provider_message_id")
    private String providerMessageId;

    @Column(name = "from_email", nullable = false)
    private String fromEmail;

    @Column(name = "from_name")
    private String fromName;

    @Column(name = "to_emails", columnDefinition = "text")
    private String toEmails;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EmailDirection direction;

    @Column(length = 500)
    private String subject;

    @Column(name = "body_text", nullable = false, columnDefinition = "text")
    private String bodyText;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_state", nullable = false)
    private DeliveryState deliveryState;

    @Column(name = "sent_at", nullable = false)
    private Instant sentAt;
}
