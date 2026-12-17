package com.erp.rh.recrutement;

import java.time.LocalDate;

public record CandidatResponse(
        Long id,
        String nom,
        String prenom,
        String email,
        String telephone,
        String cvUrl,
        String linkedinUrl,
        String competences,
        LocalDate dateCreation
) {
    public static CandidatResponse depuis(Candidat c) {
        return new CandidatResponse(
                c.getId(),
                c.getNom(),
                c.getPrenom(),
                c.getEmail(),
                c.getTelephone(),
                c.getCvUrl(),
                c.getLinkedinUrl(),
                c.getCompetences(),
                c.getDateCreation()
        );
    }
}
