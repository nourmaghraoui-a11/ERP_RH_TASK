package com.erp.rh.dossier;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DocumentRequest(
        @NotNull TypeDocument typeDocument,
        @NotBlank @Size(max = 200) String nomFichier,
        @Size(max = 500) String chemin
) {}