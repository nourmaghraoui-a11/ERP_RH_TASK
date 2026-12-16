package com.erp.rh.recrutement;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record EntretienRequest(
        @NotNull LocalDateTime dateHeure,
        @NotNull TypeEntretien typeEntretien,
        Long evaluateurId,
        @Size(max = 300) String lieuOuLien
) {}
