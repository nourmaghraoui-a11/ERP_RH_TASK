package com.erp.rh.recrutement;

import java.time.LocalDateTime;

public record EntretienResponse(
        Long id,
        Long candidatureId,
        LocalDateTime dateHeure,
        TypeEntretien typeEntretien,
        Long evaluateurId,
        String lieuOuLien,
        StatutEntretien statut,
        Integer note,
        String compteRendu
) {
    public static EntretienResponse depuis(Entretien e) {
        return new EntretienResponse(
                e.getId(),
                e.getCandidatureId(),
                e.getDateHeure(),
                e.getTypeEntretien(),
                e.getEvaluateurId(),
                e.getLieuOuLien(),
                e.getStatut(),
                e.getNote(),
                e.getCompteRendu()
        );
    }
}
