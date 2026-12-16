package com.erp.rh.paie;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record GenererBulletinRequest(
        @NotNull Long employeId,
        @NotNull @Min(2000) @Max(2100) Integer annee,
        @NotNull @Min(1) @Max(12) Integer mois,
        @PositiveOrZero @Digits(integer = 9, fraction = 3) BigDecimal primeExceptionnelle
) {}
