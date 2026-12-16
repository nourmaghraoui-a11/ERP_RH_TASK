package com.erp.rh.paie;

import java.util.List;

/** Résultat d'une génération groupée : combien de bulletins créés, et pourquoi certains employés sont ignorés. */
public record LotPaieResponse(int annee, int mois, int bulletinsGeneres, List<String> ignores) {}
