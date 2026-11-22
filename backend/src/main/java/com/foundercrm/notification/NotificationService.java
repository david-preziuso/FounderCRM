package com.foundercrm.notification;

import com.foundercrm.common.ApiException;
import com.foundercrm.security.WorkspaceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class NotificationService {

    private final NotificationRepository notifications;

    public NotificationService(NotificationRepository notifications) {
        this.notifications = notifications;
    }

    @Transactional
    public void notify(UUID workspaceId, UUID userId, String title, String body) {
        NotificationEntity notification = new NotificationEntity();
        notification.setWorkspaceId(workspaceId);
        notification.setUserId(userId);
        notification.setTitle(title);
        notification.setBody(body);
        notifications.save(notification);
    }

    @Transactional(readOnly = true)
    public List<NotificationView> list(WorkspaceContext context) {
        return notifications.findTop20ByWorkspaceIdAndUserIdOrderByCreatedAtDesc(context.workspaceId(), context.userId())
                .stream()
                .map(notification -> new NotificationView(
                        notification.getId(),
                        notification.getTitle(),
                        notification.getBody(),
                        notification.getReadAt(),
                        notification.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public long unread(WorkspaceContext context) {
        return notifications.countByWorkspaceIdAndUserIdAndReadAtIsNull(context.workspaceId(), context.userId());
    }

    @Transactional
    public NotificationView markRead(WorkspaceContext context, UUID id) {
        NotificationEntity notification = notifications.findByIdAndWorkspaceIdAndUserId(id, context.workspaceId(), context.userId())
                .orElseThrow(() -> ApiException.notFound("Notification not found."));
        if (notification.getReadAt() == null) {
            notification.setReadAt(Instant.now());
        }
        return new NotificationView(notification.getId(), notification.getTitle(), notification.getBody(),
                notification.getReadAt(), notification.getCreatedAt());
    }

    public record NotificationView(UUID id, String title, String body, Instant readAt, Instant createdAt) {
    }
}
