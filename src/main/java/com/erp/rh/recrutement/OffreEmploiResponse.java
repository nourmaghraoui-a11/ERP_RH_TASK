package com.erp.rh.recrutement;

import com.erp.rh.dossier.TypeContrat;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OffreEmploiResponse(
        Long id,
        String titre,
        String description,
        String poste,
        String departement,
        TypeContrat typeContrat,
        String lieu,
        BigDecimal salaireMin,
        BigDecimal salaireMax,
        int nombrePostes,
        StatutOffre statut,
        Long responsableId,
        LocalDate datePublication,
        LocalDate dateCloture,
        LocalDate dateCreation,
        String commentaireDirection,
        LocalDate dateSoumission,
        LocalDate dateDecisionDirection
) {
    public static OffreEmploiResponse depuis(OffreEmploi o) {
        return new OffreEmploiResponse(
                o.getId(),
                o.getTitre(),
                o.getDescription(),
                o.getPoste(),
                o.getDepartement(),
                o.getTypeContrat(),
                o.getLieu(),
                o.getSalaireMin(),
                o.getSalaireMax(),
                o.getNombrePostes(),
                o.getStatut(),
                o.getResponsableId(),
                o.getDatePublication(),
                o.getDateCloture(),
                o.getDateCreation(),
                o.getCommentaireDirection(),
                o.getDateSoumission(),
                o.getDateDecisionDirection()
        );
    }
}
