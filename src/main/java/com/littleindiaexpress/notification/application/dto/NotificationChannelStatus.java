package com.littleindiaexpress.notification.application.dto;

public record NotificationChannelStatus(
        boolean mailEnabled,
        String mailProvider,
        boolean smsEnabled,
        String smsProvider
) {
}
