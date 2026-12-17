package com.erp.rh.formation;

import java.time.LocalDate;

public record InscriptionFormationResponse(
        Long id,
        Long formationId,
        Long employeId,
        StatutInscription statut,
        LocalDate dateInscription,
        String motifDemande,
        String commentaireDecision,
        LocalDate dateDecision,
        String referenceBudget
) {
    public static InscriptionFormationResponse depuis(InscriptionFormation i) {
        return new InscriptionFormationResponse(
                i.getId(),
                i.getFormationId(),
                i.getEmployeId(),
                i.getStatut(),
                i.getDateInscription(),
                i.getMotifDemande(),
                i.getCommentaireDecision(),
                i.getDateDecision(),
                i.getReferenceBudget()
        );
    }
}
