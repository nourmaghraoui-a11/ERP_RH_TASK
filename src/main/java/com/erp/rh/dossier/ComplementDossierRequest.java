package com.erp.rh.dossier;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ComplementDossierRequest(
        @Size(max = 500) String motifComplement,
        List<@Valid DocumentRequest> justificatifs
) {}
