package com.erp.rh.formation;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FormationRequest(
        @NotBlank @Size(max = 150) String titre,
        @Size(max = 1000) String description,
        @NotNull LocalDate dateDebut,
        @NotNull LocalDate dateFin,
        @NotNull @Positive Integer dureeHeures,
        @NotNull @Positive Integer placesMax,
        @PositiveOrZero @Digits(integer = 9, fraction = 3) BigDecimal cout
) {
    public FormationRequest(String titre, String description, LocalDate dateDebut,
                            LocalDate dateFin, Integer dureeHeures, Integer placesMax) {
        this(titre, description, dateDebut, dateFin, dureeHeures, placesMax, BigDecimal.ZERO);
    }
}
