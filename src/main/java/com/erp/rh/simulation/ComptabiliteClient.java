package com.erp.rh.simulation;

import java.math.BigDecimal;

public interface ComptabiliteClient {

    record ResultatBudgetFormation(boolean disponible, String referenceBudget, String motif) {}

    String comptabiliserPaie(Long bulletinId, Long employeId, String periode,
                             BigDecimal salaireBrut, BigDecimal chargesPatronales, BigDecimal netAPayer);

    String comptabiliserNoteFrais(Long noteId, Long employeId, BigDecimal montant);

    BudgetFormation definirBudgetFormation(int annee, BigDecimal montantAlloue);

    BudgetFormation consulterBudgetFormation(int annee);

    ResultatBudgetFormation verifierEtEngagerBudgetFormation(
            Long inscriptionId, Long formationId, Long employeId, int anneeBudgetaire, BigDecimal cout);

    void libererBudgetFormation(Long inscriptionId);
}
