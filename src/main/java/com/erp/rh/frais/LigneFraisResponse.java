package com.erp.rh.frais;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LigneFraisResponse(
        Long id,
        Long noteFraisId,
        LocalDate dateDepense,
        CategorieFrais categorie,
        String description,
        BigDecimal montant,
        String codeProjet,
        String justificatif
) {
    public static LigneFraisResponse depuis(LigneFrais l) {
        return new LigneFraisResponse(
                l.getId(),
                l.getNoteFraisId(),
                l.getDateDepense(),
                l.getCategorie(),
                l.getDescription(),
                l.getMontant(),
                l.getCodeProjet(),
                l.getJustificatif()
        );
    }
}
