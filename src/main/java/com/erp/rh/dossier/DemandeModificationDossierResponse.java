package com.erp.rh.dossier;

import java.time.LocalDate;

public record DemandeModificationDossierResponse(
        Long id,
        Long dossierId,
        Long employeId,
        LocalDate dateNaissance,
        String adresse,
        String telephone,
        String contactUrgenceNom,
        String contactUrgenceTelephone,
        String motif,
        StatutModificationDossier statut,
        String commentaireRh,
        LocalDate dateCreation,
        LocalDate dateDecision
) {
    public static DemandeModificationDossierResponse depuis(DemandeModificationDossier d) {
        return new DemandeModificationDossierResponse(
                d.getId(),
                d.getDossierId(),
                d.getEmployeId(),
                d.getDateNaissance(),
                d.getAdresse(),
                d.getTelephone(),
                d.getContactUrgenceNom(),
                d.getContactUrgenceTelephone(),
                d.getMotif(),
                d.getStatut(),
                d.getCommentaireRh(),
                d.getDateCreation(),
                d.getDateDecision()
        );
    }
}
