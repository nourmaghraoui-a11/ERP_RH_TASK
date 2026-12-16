package com.erp.rh.paie;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record ProfilSalarialRequest(
        @NotNull Long employeId,
        @NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal salaireBrutBase,
        @PositiveOrZero @Digits(integer = 9, fraction = 3) BigDecimal primesFixes,
        Boolean chefDeFamille,
        @Min(0) @Max(15) Integer nombreEnfants
) {}
