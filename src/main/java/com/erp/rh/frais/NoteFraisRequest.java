package com.erp.rh.frais;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record NoteFraisRequest(
        @NotNull Long employeId,
        @NotBlank @Size(max = 150) String titre
) {}
