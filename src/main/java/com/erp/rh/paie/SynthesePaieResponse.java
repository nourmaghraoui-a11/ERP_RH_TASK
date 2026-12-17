package com.erp.rh.paie;

import java.math.BigDecimal;

public record SynthesePaieResponse(
        int annee,
        int mois,
        int nombreBulletins,
        BigDecimal masseSalarialeBrute,
        BigDecimal totalCnssSalarie,
        BigDecimal totalIrpp,
        BigDecimal totalCss,
        BigDecimal totalRemboursementsFrais,
        BigDecimal totalNetAPayer,
        BigDecimal totalChargesPatronales,
        BigDecimal coutTotalEmployeur
) {}
