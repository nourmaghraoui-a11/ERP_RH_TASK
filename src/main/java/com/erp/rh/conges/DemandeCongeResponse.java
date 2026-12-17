package com.erp.rh.conges;

import java.time.LocalDate;

public record DemandeCongeResponse(
        Long id,
        Long employeId,
        TypeConge typeConge,
        LocalDate dateDebut,
        LocalDate dateFin,
        String motif,
        StatutConge statut,
        LocalDate dateDemande,
        String commentaireManager
) {
    public static DemandeCongeResponse depuis(DemandeConge d) {
        return new DemandeCongeResponse(
                d.getId(),
                d.getEmployeId(),
                d.getTypeConge(),
                d.getDateDebut(),
                d.getDateFin(),
                d.getMotif(),
                d.getStatut(),
                d.getDateDemande(),
                d.getCommentaireManager()
        );
    }
}
