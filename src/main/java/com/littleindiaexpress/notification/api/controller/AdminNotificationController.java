package com.littleindiaexpress.notification.api.controller;

import com.littleindiaexpress.notification.application.dto.NotificationChannelStatus;
import com.littleindiaexpress.notification.application.dto.NotificationResponse;
import com.littleindiaexpress.notification.application.port.in.ListNotificationsUseCase;
import com.littleindiaexpress.notification.application.service.NotificationApplicationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/notifications")
public class AdminNotificationController {

    private static final int MAX_LIMIT = 200;

    private final ListNotificationsUseCase notifications;
    private final NotificationApplicationService notificationService;

    public AdminNotificationController(
            ListNotificationsUseCase notifications,
            NotificationApplicationService notificationService
    ) {
        this.notifications = notifications;
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<NotificationResponse> list(@RequestParam(defaultValue = "50") int limit) {
        return notifications.listRecent(Math.clamp(limit, 1, MAX_LIMIT));
    }

    @GetMapping("/channels")
    public NotificationChannelStatus channels() {
        return notificationService.channelStatus();
    }
}
