package com.polspeak.notification.notification;

/**
 * What a notification says.
 *
 * @param link path in the frontend
 */
public record NotificationContent(NotificationType type, String title, String text, String link) {}
