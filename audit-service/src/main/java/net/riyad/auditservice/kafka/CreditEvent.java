package net.riyad.auditservice.kafka;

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
}
