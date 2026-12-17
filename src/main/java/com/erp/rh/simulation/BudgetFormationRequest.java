package com.erp.rh.simulation;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;

public record BudgetFormationRequest(
        @NotNull @PositiveOrZero @Digits(integer = 9, fraction = 3) BigDecimal montantAlloue
) {}
