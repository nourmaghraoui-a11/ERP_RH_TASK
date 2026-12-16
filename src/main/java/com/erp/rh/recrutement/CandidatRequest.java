package com.erp.rh.recrutement;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CandidatRequest(
        @NotBlank @Size(max = 100) String nom,
        @NotBlank @Size(max = 100) String prenom,
        @NotBlank @Email @Size(max = 150) String email,
        @Size(max = 30) String telephone,
        @Size(max = 500) String cvUrl,
        @Size(max = 300) String linkedinUrl,
        @Size(max = 1000) String competences
) {}
