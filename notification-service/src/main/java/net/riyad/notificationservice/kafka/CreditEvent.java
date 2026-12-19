package net.riyad.notificationservice.kafka;

import java.math.BigDecimal;

public record CreditEvent(
        String eventId,
        String eventType,
        String reference,
        Long customerId,
        String username,
        String channel,
        BigDecimal amount,
        Integer durationMonths,
        String status,
        String reason,
        String createdAt,
        String decidedAt,
        String decidedBy,
        String occurredAt
) {
    public static final String DECIDED = "CREDIT_REQUEST_DECIDED";
}
