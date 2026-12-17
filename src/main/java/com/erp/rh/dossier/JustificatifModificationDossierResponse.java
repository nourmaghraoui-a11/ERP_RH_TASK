package com.erp.rh.dossier;

import java.time.LocalDate;

public record JustificatifModificationDossierResponse(
        Long id,
        Long demandeId,
        TypeDocument typeDocument,
        String nomFichier,
        LocalDate dateAjout
) {
    public static JustificatifModificationDossierResponse depuis(JustificatifModificationDossier j) {
        return new JustificatifModificationDossierResponse(
                j.getId(),
                j.getDemandeId(),
                j.getTypeDocument(),
                j.getNomFichier(),
                j.getDateAjout()
        );
    }
}
