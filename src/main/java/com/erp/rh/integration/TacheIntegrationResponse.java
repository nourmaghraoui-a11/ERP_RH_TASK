package com.erp.rh.integration;

import java.time.LocalDate;

public record TacheIntegrationResponse(
        Long id,
        Long parcoursId,
        String titre,
        String description,
        CategorieTache categorie,
        Long responsableId,
        LocalDate dateEcheance,
        StatutTache statut,
        boolean obligatoire,
        LocalDate dateCompletion
) {
    public static TacheIntegrationResponse depuis(TacheIntegration t) {
        return new TacheIntegrationResponse(
                t.getId(),
                t.getParcoursId(),
                t.getTitre(),
                t.getDescription(),
                t.getCategorie(),
                t.getResponsableId(),
                t.getDateEcheance(),
                t.getStatut(),
                t.isObligatoire(),
                t.getDateCompletion()
        );
    }
}
