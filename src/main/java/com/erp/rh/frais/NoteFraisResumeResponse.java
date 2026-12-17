package com.erp.rh.frais;

import java.math.BigDecimal;
import java.time.LocalDate;

public record NoteFraisResumeResponse(
        Long id,
        Long employeId,
        String titre,
        StatutNoteFrais statut,
        BigDecimal montantTotal,
        LocalDate dateCreation,
        LocalDate dateSoumission,
        LocalDate dateDecision,
        String commentaireDecision,
        LocalDate dateValidation,
        String referenceComptable,
        Long bulletinPaieId,
        LocalDate dateRemboursement
) {
    public static NoteFraisResumeResponse depuis(NoteFrais n) {
        return new NoteFraisResumeResponse(
                n.getId(),
                n.getEmployeId(),
                n.getTitre(),
                n.getStatut(),
                n.getMontantTotal(),
                n.getDateCreation(),
                n.getDateSoumission(),
                n.getDateDecision(),
                n.getCommentaireDecision(),
                n.getDateValidation(),
                n.getReferenceComptable(),
                n.getBulletinPaieId(),
                n.getDateRemboursement()
        );
    }
}
