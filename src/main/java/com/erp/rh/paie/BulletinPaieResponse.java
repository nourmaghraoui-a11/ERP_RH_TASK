package com.erp.rh.paie;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BulletinPaieResponse(
        Long id,
        Long employeId,
        int annee,
        int mois,
        BigDecimal salaireBase,
        BigDecimal primesFixes,
        BigDecimal primeExceptionnelle,
        int joursAbsenceNonPayee,
        BigDecimal retenueAbsence,
        BigDecimal salaireBrut,
        BigDecimal cnssSalarie,
        BigDecimal irpp,
        BigDecimal css,
        BigDecimal remboursementFrais,
        BigDecimal netAPayer,
        BigDecimal chargesPatronales,
        BigDecimal coutEmployeur,
        StatutBulletin statut,
        String referenceComptable,
        String referenceVirement,
        LocalDate dateGeneration,
        LocalDate datePaiement,
        String commentaireCorrection
) {
    public static BulletinPaieResponse depuis(BulletinPaie b) {
        return new BulletinPaieResponse(
                b.getId(),
                b.getEmployeId(),
                b.getAnnee(),
                b.getMois(),
                b.getSalaireBase(),
                b.getPrimesFixes(),
                b.getPrimeExceptionnelle(),
                b.getJoursAbsenceNonPayee(),
                b.getRetenueAbsence(),
                b.getSalaireBrut(),
                b.getCnssSalarie(),
                b.getIrpp(),
                b.getCss(),
                b.getRemboursementFrais(),
                b.getNetAPayer(),
                b.getChargesPatronales(),
                b.getCoutEmployeur(),
                b.getStatut(),
                b.getReferenceComptable(),
                b.getReferenceVirement(),
                b.getDateGeneration(),
                b.getDatePaiement(),
                b.getCommentaireCorrection()
        );
    }
}
