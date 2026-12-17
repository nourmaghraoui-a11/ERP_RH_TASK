package com.erp.rh.commun.employe;

import java.time.LocalDate;

public record EmployeResponse(
        Long id,
        String matricule,
        String nom,
        String prenom,
        String email,
        String telephone,
        String poste,
        String departement,
        LocalDate dateEmbauche,
        Long managerId,
        RoleEmploye role,
        StatutEmploye statut,
        LocalDate dateCreation
) {
    public static EmployeResponse depuis(Employe e) {
        return new EmployeResponse(
                e.getId(),
                e.getMatricule(),
                e.getNom(),
                e.getPrenom(),
                e.getEmail(),
                e.getTelephone(),
                e.getPoste(),
                e.getDepartement(),
                e.getDateEmbauche(),
                e.getManagerId(),
                e.getRole(),
                e.getStatut(),
                e.getDateCreation()
        );
    }
}
