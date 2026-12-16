package com.erp.rh.integration;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TacheIntegrationRequest(
        @NotBlank @Size(max = 150) String titre,
        @Size(max = 500) String description,
        @NotNull CategorieTache categorie,
        Long responsableId,
        LocalDate dateEcheance,
        Boolean obligatoire
) {}
