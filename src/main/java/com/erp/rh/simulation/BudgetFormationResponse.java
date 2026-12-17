package com.erp.rh.simulation;

import java.math.BigDecimal;

public record BudgetFormationResponse(
        Integer annee,
        BigDecimal montantAlloue,
        BigDecimal montantEngage,
        BigDecimal montantDisponible
) {
    public static BudgetFormationResponse depuis(BudgetFormation b) {
        BigDecimal disponible = b.getMontantAlloue().subtract(b.getMontantEngage());
        return new BudgetFormationResponse(
                b.getAnnee(),
                b.getMontantAlloue(),
                b.getMontantEngage(),
                disponible
        );
    }
}
