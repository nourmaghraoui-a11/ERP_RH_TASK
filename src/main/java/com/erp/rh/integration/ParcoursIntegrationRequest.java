package com.erp.rh.integration;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ParcoursIntegrationRequest(
        @NotNull Long employeId,
        Long tuteurId,
        @NotNull LocalDate dateDebut,
        @NotNull LocalDate dateFinPrevue,
        @Size(max = 1000) String commentaire,
        Boolean genererTachesParDefaut
) {}
