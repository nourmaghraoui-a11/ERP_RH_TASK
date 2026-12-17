package com.erp.rh.dossier;

import jakarta.validation.constraints.Size;

public record DecisionModificationDossierRequest(
        @Size(max = 500) String commentaire
) {}
