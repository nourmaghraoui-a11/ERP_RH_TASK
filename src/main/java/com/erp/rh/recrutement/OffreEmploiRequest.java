package com.erp.rh.recrutement;

import com.erp.rh.dossier.TypeContrat;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OffreEmploiRequest(
        @NotBlank @Size(max = 150) String titre,
        @NotBlank @Size(max = 2000) String description,
        @NotBlank @Size(max = 100) String poste,
        @NotBlank @Size(max = 100) String departement,
        @NotNull TypeContrat typeContrat,
        @Size(max = 150) String lieu,
        @PositiveOrZero BigDecimal salaireMin,
        @PositiveOrZero BigDecimal salaireMax,
        @Min(1) Integer nombrePostes,
        Long responsableId,
        LocalDate dateCloture
) {}
