package org.example.confirmationservice.domain.enums;

public enum HistoryAction {
    CREATED,
    NOTIFICATION_SENT,
    NOTIFICATION_FAILED,
    NOTIFICATION_RETRIED,
    CONFIRMED,
    REJECTED,
    EXPIRED,
    CANCELLED
}
