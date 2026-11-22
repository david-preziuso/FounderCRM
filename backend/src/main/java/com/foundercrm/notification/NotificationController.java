package com.foundercrm.notification;

import com.foundercrm.security.WorkspaceContext;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    public List<NotificationService.NotificationView> list(WorkspaceContext context) {
        return notifications.list(context);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unread(WorkspaceContext context) {
        return Map.of("count", notifications.unread(context));
    }

    @PostMapping("/{id}/read")
    public NotificationService.NotificationView read(WorkspaceContext context, @PathVariable UUID id) {
        return notifications.markRead(context, id);
    }
}
