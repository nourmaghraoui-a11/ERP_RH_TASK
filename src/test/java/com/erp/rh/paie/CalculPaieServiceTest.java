package com.erp.rh.paie;

import com.erp.rh.paie.CalculPaieService.EntreesPaie;
import com.erp.rh.paie.CalculPaieService.ResultatPaie;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CalculPaieServiceTest {

    private final CalculPaieService calcul = new CalculPaieService(ParametresPaie.parDefaut());

    private static BigDecimal d(String valeur) {
        return new BigDecimal(valeur);
    }

    private static void assertMontant(String attendu, BigDecimal reel) {
        assertEquals(0, d(attendu).compareTo(reel), "attendu " + attendu + " mais obtenu " + reel);
    }

    @Test
    void salaireStandardAvecChefDeFamille() {
        ResultatPaie r = calcul.calculer(new EntreesPaie(
                d("3000.000"), BigDecimal.ZERO, BigDecimal.ZERO, 0, true, 0, BigDecimal.ZERO));

        assertMontant("3000.000", r.salaireBrut());
        assertMontant("275.400", r.cnssSalarie());
        assertMontant("568.872", r.irpp());
        assertMontant("25.329", r.css());
        assertMontant("2130.399", r.netAPayer());
        assertMontant("497.100", r.chargesPatronales());
        assertMontant("3497.100", r.coutEmployeur());
    }

    @Test
    void absencesNonPayeesPrimesEtRemboursementDeFrais() {
        ResultatPaie r = calcul.calculer(new EntreesPaie(
                d("3000.000"), d("200"), d("500"), 3, false, 2, d("120.500")));

        assertMontant("300.000", r.retenueAbsence());   // 3000 / 30 * 3 jours
        assertMontant("3400.000", r.salaireBrut());     // 3000 + 200 + 500 - 300
        // le remboursement de frais s'ajoute au net sans être imposé
        assertMontant("2491.547", r.netAPayer());
    }

    @Test
    void petitSalaireNonImposableParLIrpp() {
        ResultatPaie r = calcul.calculer(new EntreesPaie(
                d("500.000"), BigDecimal.ZERO, BigDecimal.ZERO, 0, false, 0, BigDecimal.ZERO));

        assertMontant("0.000", r.irpp());
        assertMontant("45.900", r.cnssSalarie());
    }

    @Test
    void moisEntierSansSoldeDonneUnBulletinNul() {
        ResultatPaie r = calcul.calculer(new EntreesPaie(
                d("9000.000"), BigDecimal.ZERO, BigDecimal.ZERO, 30, false, 0, BigDecimal.ZERO));

        assertMontant("0.000", r.salaireBrut());
        assertMontant("0.000", r.netAPayer());
    }
}
