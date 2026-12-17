package com.erp.rh.integration;

import java.time.LocalDate;

public record ParcoursIntegrationResponse(
        Long id,
        Long employeId,
        Long tuteurId,
        LocalDate dateDebut,
        LocalDate dateFinPrevue,
        LocalDate dateFinReelle,
        StatutIntegration statut,
        String commentaire,
        DecisionPeriodeEssai decisionPeriodeEssai,
        LocalDate dateEvaluationEssai,
        String commentaireEvaluation
) {
    public static ParcoursIntegrationResponse depuis(ParcoursIntegration p) {
        return new ParcoursIntegrationResponse(
                p.getId(),
                p.getEmployeId(),
                p.getTuteurId(),
                p.getDateDebut(),
                p.getDateFinPrevue(),
                p.getDateFinReelle(),
                p.getStatut(),
                p.getCommentaire(),
                p.getDecisionPeriodeEssai(),
                p.getDateEvaluationEssai(),
                p.getCommentaireEvaluation()
        );
    }
}
