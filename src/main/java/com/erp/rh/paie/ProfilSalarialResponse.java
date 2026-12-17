package com.erp.rh.paie;

import java.math.BigDecimal;

public record ProfilSalarialResponse(
        Long id,
        Long employeId,
        BigDecimal salaireBrutBase,
        BigDecimal primesFixes,
        boolean chefDeFamille,
        int nombreEnfants
) {
    public static ProfilSalarialResponse depuis(ProfilSalarial p) {
        return new ProfilSalarialResponse(
                p.getId(),
                p.getEmployeId(),
                p.getSalaireBrutBase(),
                p.getPrimesFixes(),
                p.isChefDeFamille(),
                p.getNombreEnfants()
        );
    }
}
