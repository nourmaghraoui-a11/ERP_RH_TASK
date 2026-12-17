package com.erp.rh.paie;

import java.math.BigDecimal;
import java.util.List;

/**
 * Paramètres de calcul de la paie (montants en dinars tunisiens, TND).
 *
 * ATTENTION : valeurs SIMPLIFIEES à but pédagogique (CNSS, IRPP, CSS). Les taux CNSS/CSS sont
 * modifiables dans application-local.properties (erp.paie.*), le barème et les déductions
 * se changent dans parDefaut(). À vérifier avec la législation en vigueur avant tout usage réel.
 */
public record ParametresPaie(
        BigDecimal tauxCnssSalarie,
        BigDecimal tauxCnssPatronal,
        BigDecimal tauxCss,
        BigDecimal tauxFraisProfessionnels,
        BigDecimal plafondFraisProfessionnels,
        BigDecimal deductionChefDeFamille,
        BigDecimal deductionParEnfant,
        int maxEnfantsDeductibles,
        int joursBaseMensuelle,
        List<Tranche> bareme
) {

    /** Tranche annuelle du barème IRPP. limiteHaute == null signifie « sans limite ». */
    public record Tranche(BigDecimal limiteHaute, BigDecimal taux) {}

    public static ParametresPaie parDefaut() {
        return new ParametresPaie(
                new BigDecimal("0.0918"),   // CNSS part salariale
                new BigDecimal("0.1657"),   // CNSS part patronale
                new BigDecimal("0.01"),     // Contribution sociale de solidarité
                new BigDecimal("0.10"),     // frais professionnels : 10 % du revenu...
                new BigDecimal("2000"),     // ...plafonnés à 2000 TND par an
                new BigDecimal("300"),      // déduction chef de famille (par an)
                new BigDecimal("100"),      // déduction par enfant à charge (par an)
                4,
                30,
                List.of(
                        new Tranche(new BigDecimal("5000"), new BigDecimal("0.00")),
                        new Tranche(new BigDecimal("20000"), new BigDecimal("0.26")),
                        new Tranche(new BigDecimal("30000"), new BigDecimal("0.28")),
                        new Tranche(new BigDecimal("50000"), new BigDecimal("0.32")),
                        new Tranche(null, new BigDecimal("0.35"))
                )
        );
    }
}
