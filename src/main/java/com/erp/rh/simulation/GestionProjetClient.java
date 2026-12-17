package com.erp.rh.simulation;

import java.math.BigDecimal;
import java.util.List;

public interface GestionProjetClient {

    record Projet(String code, String nom, boolean actif) {}

    List<Projet> lister();

    Projet verifierProjetActif(String code);

    void imputerFrais(String codeProjet, Long noteFraisId, BigDecimal montant);
}
