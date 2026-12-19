package net.riyad.creditservice.dto;

import java.time.LocalDate;

public record DashboardResponse(
        long pending,
        long accepted,
        long refused,
        long total,
        long treated,
        double averageDecisionDelayHours,
        double averageDecisionDelaySeconds,
        LocalDate from,
        LocalDate to
) {
}
