package net.riyad.auditservice.dto;

import net.riyad.auditservice.entities.AuditEntry;

import java.math.BigDecimal;
import java.time.Instant;

public record AuditEntryResponse(
        Long id,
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
        String decidedBy,
        String occurredAt,
        Instant recordedAt
) {
    public static AuditEntryResponse from(AuditEntry e) {
        return new AuditEntryResponse(e.getId(), e.getEventId(), e.getEventType(), e.getReference(),
                e.getCustomerId(), e.getUsername(), e.getChannel(), e.getAmount(), e.getDurationMonths(),
                e.getStatus(), e.getReason(), e.getDecidedBy(), e.getOccurredAt(), e.getRecordedAt());
    }
}
