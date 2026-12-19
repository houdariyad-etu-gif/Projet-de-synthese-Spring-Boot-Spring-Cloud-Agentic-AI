package net.riyad.creditservice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CreateCreditRequest(
        @NotNull(message = "Le montant est obligatoire")
        @DecimalMin(value = "100.00", message = "Le montant doit etre au moins 100 MAD")
        BigDecimal amount,

        @NotNull(message = "La duree est obligatoire")
        @Min(value = 1, message = "La duree doit etre au moins 1 mois")
        @Max(value = 360, message = "La duree ne peut pas depasser 360 mois")
        Integer durationMonths
) {
}
