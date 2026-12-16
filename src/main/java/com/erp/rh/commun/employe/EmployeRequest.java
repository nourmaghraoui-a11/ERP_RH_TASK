package com.erp.rh.commun.employe;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record EmployeRequest(
        @Size(max = 30) String matricule,
        @NotBlank @Size(max = 100) String nom,
        @NotBlank @Size(max = 100) String prenom,
        @NotBlank @Email @Size(max = 150) String email,
        @Size(max = 30) String telephone,
        @NotBlank @Size(max = 100) String poste,
        @NotBlank @Size(max = 100) String departement,
        @NotNull LocalDate dateEmbauche,
        Long managerId,
        RoleEmploye role,
        StatutEmploye statut
) {}
