package com.erp.rh.frais;

import java.math.BigDecimal;

/** Catégories de dépenses. Le plafond (en TND) s'applique à une ligne ; null = pas de plafond. */
public enum CategorieFrais {
    TRANSPORT(null),
    HEBERGEMENT(new BigDecimal("250.000")),
    RESTAURATION(new BigDecimal("80.000")),
    FOURNITURES(null),
    TELECOM(null),
    AUTRE(null);

    private final BigDecimal plafondParLigne;

    CategorieFrais(BigDecimal plafondParLigne) {
        this.plafondParLigne = plafondParLigne;
    }

    public BigDecimal getPlafondParLigne() {
        return plafondParLigne;
    }
}
