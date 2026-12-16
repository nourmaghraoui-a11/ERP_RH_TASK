package com.erp.rh.recrutement;

import com.erp.rh.commun.employe.RoleEmploye;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record EmbaucheRequest(
        @NotNull LocalDate dateEmbauche,
        @Email @Size(max = 150) String emailProfessionnel,
        Long managerId,
        RoleEmploye role,
        Boolean demarrerIntegration,
        Long tuteurIntegrationId,
        @Min(1) Integer dureeIntegrationJours
) {}
