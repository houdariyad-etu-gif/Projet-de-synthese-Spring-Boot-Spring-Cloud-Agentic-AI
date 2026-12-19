package net.riyad.creditservice.dto;

import net.riyad.creditservice.entities.Channel;
import net.riyad.creditservice.entities.CreditRequest;
import net.riyad.creditservice.entities.CreditStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record CreditRequestResponse(
        String reference,
        Long customerId,
        String username,
        Channel channel,
        BigDecimal amount,
        Integer durationMonths,
        CreditStatus status,
        String reason,
        Instant createdAt,
        Instant decidedAt,
        String decidedBy
) {
    public static CreditRequestResponse from(CreditRequest r) {
        return new CreditRequestResponse(
                r.getReference(), r.getCustomerId(), r.getUsername(), r.getChannel(),
                r.getAmount(), r.getDurationMonths(), r.getStatus(), r.getReason(),
                r.getCreatedAt(), r.getDecidedAt(), r.getDecidedBy());
    }
}
