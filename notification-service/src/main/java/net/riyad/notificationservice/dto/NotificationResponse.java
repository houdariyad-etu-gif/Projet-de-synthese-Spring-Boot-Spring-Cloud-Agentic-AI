package net.riyad.notificationservice.dto;

import net.riyad.notificationservice.entities.Notification;

import java.time.Instant;

public record NotificationResponse(
        Long id,
        String eventId,
        String reference,
        Long customerId,
        String username,
        String channel,
        String status,
        String reason,
        String decidedAt,
        Instant receivedAt,
        String message
) {
    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(n.getId(), n.getEventId(), n.getReference(), n.getCustomerId(),
                n.getUsername(), n.getChannel(), n.getStatus(), n.getReason(), n.getDecidedAt(),
                n.getReceivedAt(), n.getMessage());
    }
}
