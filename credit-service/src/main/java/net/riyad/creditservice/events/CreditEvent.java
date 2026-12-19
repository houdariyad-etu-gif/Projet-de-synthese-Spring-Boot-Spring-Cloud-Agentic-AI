package net.riyad.creditservice.events;

import java.math.BigDecimal;

/**
 * Evenement Kafka publie par le service credit.
 * Toutes les dates sont des chaines ISO-8601 pour un format stable.
 */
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
    public static final String CREATED = "CREDIT_REQUEST_CREATED";
    public static final String DECIDED = "CREDIT_REQUEST_DECIDED";
}
