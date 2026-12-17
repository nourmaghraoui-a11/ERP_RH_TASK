package com.erp.rh.paie;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DecisionBulletinRequest(
        @NotBlank @Size(max = 500) String commentaire
) {}
