package com.erp.rh.frais;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LigneFraisRequest(
        @NotNull @PastOrPresent LocalDate dateDepense,
        @NotNull CategorieFrais categorie,
        @NotBlank @Size(max = 300) String description,
        @NotNull @Positive @Digits(integer = 9, fraction = 3) BigDecimal montant,
        @Size(max = 30) String codeProjet,
        @Size(max = 200) String justificatif
) {}
