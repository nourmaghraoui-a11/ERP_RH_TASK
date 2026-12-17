package com.erp.rh.dossier;

import java.time.LocalDate;

public record DossierEmployeResponse(
        Long id,
        Long employeId,
        LocalDate dateNaissance,
        String adresse,
        String telephone,
        String contactUrgenceNom,
        String contactUrgenceTelephone,
        String poste,
        String departement,
        LocalDate dateEmbauche,
        TypeContrat typeContrat
) {
    public static DossierEmployeResponse depuis(DossierEmploye d) {
        return new DossierEmployeResponse(
                d.getId(),
                d.getEmployeId(),
                d.getDateNaissance(),
                d.getAdresse(),
                d.getTelephone(),
                d.getContactUrgenceNom(),
                d.getContactUrgenceTelephone(),
                d.getPoste(),
                d.getDepartement(),
                d.getDateEmbauche(),
                d.getTypeContrat()
        );
    }
}
