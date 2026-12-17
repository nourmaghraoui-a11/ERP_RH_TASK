package com.erp.rh.integration;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EvaluationPeriodeEssaiRequest(
        @NotNull DecisionPeriodeEssai decision,
        @Size(max = 1000) String commentaire
) {}
