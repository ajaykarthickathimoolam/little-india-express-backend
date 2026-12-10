package com.littleindiaexpress.notification.application.port.in;

import com.littleindiaexpress.notification.application.dto.NotificationResponse;

import java.util.List;

public interface ListNotificationsUseCase {

    List<NotificationResponse> listRecent(int limit);
}
