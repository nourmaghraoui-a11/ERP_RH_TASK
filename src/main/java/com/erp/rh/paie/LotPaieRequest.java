package com.erp.rh.paie;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record LotPaieRequest(
        @NotNull @Min(2000) @Max(2100) Integer annee,
        @NotNull @Min(1) @Max(12) Integer mois
) {}
