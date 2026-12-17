package com.erp.rh.formation;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FormationResponse(
        Long id,
        String titre,
        String description,
        LocalDate dateDebut,
        LocalDate dateFin,
        Integer dureeHeures,
        Integer placesMax,
        BigDecimal cout,
        boolean actif
) {
    public static FormationResponse depuis(Formation f) {
        return new FormationResponse(
                f.getId(),
                f.getTitre(),
                f.getDescription(),
                f.getDateDebut(),
                f.getDateFin(),
                f.getDureeHeures(),
                f.getPlacesMax(),
                f.getCout(),
                f.isActif()
        );
    }
}
