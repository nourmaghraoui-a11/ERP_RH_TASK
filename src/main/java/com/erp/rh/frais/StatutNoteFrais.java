package com.erp.rh.frais;

/**
 * Cycle de vie d'une note de frais :
 * BROUILLON -> SOUMISE -> APPROUVEE (manager) -> VALIDEE (comptabilité) -> REMBOURSEE (via la paie).
 * Un refus (manager ou comptabilité) donne REFUSEE ; on peut ANNULER tant que la note n'est pas approuvée.
 */
public enum StatutNoteFrais {
    BROUILLON, SOUMISE, APPROUVEE, REFUSEE, VALIDEE, REMBOURSEE, ANNULEE
}
