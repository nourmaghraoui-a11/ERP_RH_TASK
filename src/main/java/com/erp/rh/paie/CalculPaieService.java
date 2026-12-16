package com.erp.rh.paie;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Calcul pur d'un bulletin de paie mensuel : aucune base de données, aucun appel externe.
 * C'est volontaire, pour pouvoir tester les règles de calcul facilement.
 */
@Component
public class CalculPaieService {

    private static final int ECHELLE = 3; // le dinar se divise en 1000 millimes
    private static final BigDecimal DOUZE = BigDecimal.valueOf(12);

    public record EntreesPaie(
            BigDecimal salaireBase,
            BigDecimal primesFixes,
            BigDecimal primeExceptionnelle,
            int joursAbsenceNonPayee,
            boolean chefDeFamille,
            int nombreEnfants,
            BigDecimal remboursementFrais
    ) {}

    public record ResultatPaie(
            BigDecimal retenueAbsence,
            BigDecimal salaireBrut,
            BigDecimal cnssSalarie,
            BigDecimal irpp,
            BigDecimal css,
            BigDecimal netAPayer,
            BigDecimal chargesPatronales,
            BigDecimal coutEmployeur
    ) {}

    private final ParametresPaie p;

    public CalculPaieService(ParametresPaie parametres) {
        this.p = parametres;
    }

    public ResultatPaie calculer(EntreesPaie e) {
        BigDecimal primeExceptionnelle = valeur(e.primeExceptionnelle());
        BigDecimal remboursement = valeur(e.remboursementFrais());

        // 1. Brut : base + primes - retenue pour absences non payées (base / 30 par jour)
        BigDecimal retenueAbsence = e.salaireBase()
                .multiply(BigDecimal.valueOf(e.joursAbsenceNonPayee()))
                .divide(BigDecimal.valueOf(p.joursBaseMensuelle()), ECHELLE, RoundingMode.HALF_UP);
        BigDecimal brut = e.salaireBase().add(valeur(e.primesFixes())).add(primeExceptionnelle)
                .subtract(retenueAbsence).max(BigDecimal.ZERO).setScale(ECHELLE, RoundingMode.HALF_UP);

        // 2. Cotisations sociales
        BigDecimal cnssSalarie = arrondir(brut.multiply(p.tauxCnssSalarie()));
        BigDecimal chargesPatronales = arrondir(brut.multiply(p.tauxCnssPatronal()));

        // 3. Revenu net imposable annuel (après CNSS, frais professionnels et charges de famille)
        BigDecimal netAnnuel = brut.subtract(cnssSalarie).multiply(DOUZE);
        BigDecimal fraisPro = netAnnuel.multiply(p.tauxFraisProfessionnels()).min(p.plafondFraisProfessionnels());
        BigDecimal deductions = fraisPro;
        if (e.chefDeFamille()) {
            deductions = deductions.add(p.deductionChefDeFamille());
        }
        int enfants = Math.min(Math.max(e.nombreEnfants(), 0), p.maxEnfantsDeductibles());
        deductions = deductions.add(p.deductionParEnfant().multiply(BigDecimal.valueOf(enfants)));
        BigDecimal revenuImposable = netAnnuel.subtract(deductions).max(BigDecimal.ZERO);

        // 4. IRPP (barème progressif annuel, retenu par douzième) et CSS
        BigDecimal irpp = arrondir(impotAnnuel(revenuImposable).divide(DOUZE, ECHELLE + 4, RoundingMode.HALF_UP));
        BigDecimal css = arrondir(revenuImposable.multiply(p.tauxCss()).divide(DOUZE, ECHELLE + 4, RoundingMode.HALF_UP));

        // 5. Net à payer = brut - retenues + remboursement de frais (non imposable)
        BigDecimal net = brut.subtract(cnssSalarie).subtract(irpp).subtract(css).add(remboursement)
                .setScale(ECHELLE, RoundingMode.HALF_UP);
        BigDecimal coutEmployeur = brut.add(chargesPatronales).setScale(ECHELLE, RoundingMode.HALF_UP);

        return new ResultatPaie(retenueAbsence, brut, cnssSalarie, irpp, css, net, chargesPatronales, coutEmployeur);
    }

    private BigDecimal impotAnnuel(BigDecimal revenu) {
        BigDecimal impot = BigDecimal.ZERO;
        BigDecimal borneBasse = BigDecimal.ZERO;
        for (ParametresPaie.Tranche tranche : p.bareme()) {
            if (revenu.compareTo(borneBasse) <= 0) {
                break;
            }
            BigDecimal borneHaute = tranche.limiteHaute() == null ? revenu : revenu.min(tranche.limiteHaute());
            impot = impot.add(borneHaute.subtract(borneBasse).multiply(tranche.taux()));
            if (tranche.limiteHaute() == null) {
                break;
            }
            borneBasse = tranche.limiteHaute();
        }
        return impot;
    }

    private static BigDecimal arrondir(BigDecimal montant) {
        return montant.setScale(ECHELLE, RoundingMode.HALF_UP);
    }

    private static BigDecimal valeur(BigDecimal montant) {
        return montant == null ? BigDecimal.ZERO : montant;
    }
}
