package com.erp.rh.dossier;

import java.util.List;

public record DemandeModificationResponse(
        DemandeModificationDossierResponse demande,
        List<JustificatifModificationDossierResponse> justificatifs
) {
    public static DemandeModificationResponse depuis(DemandeModificationDossier demande,
                                                     List<JustificatifModificationDossier> justificatifs) {
        return new DemandeModificationResponse(
                DemandeModificationDossierResponse.depuis(demande),
                justificatifs.stream().map(JustificatifModificationDossierResponse::depuis).toList()
        );
    }
}
