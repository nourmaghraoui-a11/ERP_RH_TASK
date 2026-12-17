package com.erp.rh.dossier;

import java.time.LocalDate;

public record DocumentEmployeResponse(
        Long id,
        Long dossierId,
        TypeDocument typeDocument,
        String nomFichier,
        LocalDate dateAjout
) {
    public static DocumentEmployeResponse depuis(DocumentEmploye doc) {
        return new DocumentEmployeResponse(
                doc.getId(),
                doc.getDossierId(),
                doc.getTypeDocument(),
                doc.getNomFichier(),
                doc.getDateAjout()
        );
    }
}
