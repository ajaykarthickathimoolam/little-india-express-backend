package com.littleindiaexpress.notification.application.port.out;

import com.littleindiaexpress.notification.domain.model.Notification;

public interface NotificationChannel {

    /** Returns a short provider detail string on success; throws on failure. */
    String send(Notification notification);
}
