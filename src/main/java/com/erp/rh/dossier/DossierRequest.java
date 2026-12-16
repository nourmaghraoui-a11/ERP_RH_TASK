package com.erp.rh.dossier;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record DossierRequest(
        @NotNull Long employeId,
        @Past LocalDate dateNaissance,
        @Size(max = 300) String adresse,
        @Size(max = 30) String telephone,
        @Size(max = 100) String contactUrgenceNom,
        @Size(max = 30) String contactUrgenceTelephone,
        @Size(max = 100) String poste,
        @Size(max = 100) String departement,
        LocalDate dateEmbauche,
        TypeContrat typeContrat
) {}