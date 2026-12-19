package net.riyad.creditservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DecisionRequest(
        @NotNull(message = "La decision est obligatoire (ACCEPTED ou REFUSED)")
        String decision,

        @NotBlank(message = "Le motif est obligatoire")
        String reason
) {
}
