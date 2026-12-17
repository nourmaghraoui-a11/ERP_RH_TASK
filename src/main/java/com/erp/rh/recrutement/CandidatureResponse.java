package com.erp.rh.recrutement;

import java.time.LocalDate;

public record CandidatureResponse(
        Long id,
        Long offreId,
        Long candidatId,
        StatutCandidature statut,
        String lettreMotivation,
        String commentaireRh,
        LocalDate dateCandidature
) {
    public static CandidatureResponse depuis(Candidature c) {
        return new CandidatureResponse(
                c.getId(),
                c.getOffreId(),
                c.getCandidatId(),
                c.getStatut(),
                c.getLettreMotivation(),
                c.getCommentaireRh(),
                c.getDateCandidature()
        );
    }
}
