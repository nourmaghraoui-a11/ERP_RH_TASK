package com.erp.rh.formation;

import jakarta.validation.constraints.*;

import java.time.LocalDate;

public record FormationRequest(
        @NotBlank @Size(max = 150) String titre,
        @Size(max = 1000) String description,
        @NotNull LocalDate dateDebut,
        @NotNull LocalDate dateFin,
        @NotNull @Positive Integer dureeHeures,
        @NotNull @Positive Integer placesMax
) {}