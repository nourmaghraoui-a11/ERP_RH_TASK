package com.erp.rh.dossier;

import java.util.List;

public record DemandeModificationResponse(
        DemandeModificationDossier demande,
        List<JustificatifModificationDossier> justificatifs
) {}
