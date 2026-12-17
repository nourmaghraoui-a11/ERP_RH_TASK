package com.erp.rh.dossier;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record DemandeModificationRequest(
        @Past LocalDate dateNaissance,
        @Size(max = 300) String adresse,
        @Size(max = 30) String telephone,
        @Size(max = 100) String contactUrgenceNom,
        @Size(max = 30) String contactUrgenceTelephone,
        @NotBlank @Size(max = 500) String motif,
        List<@Valid DocumentRequest> justificatifs
) {}
