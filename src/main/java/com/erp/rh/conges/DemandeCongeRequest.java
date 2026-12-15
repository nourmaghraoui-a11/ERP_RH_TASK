package com.erp.rh.conges;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record DemandeCongeRequest(
        @NotNull Long employeId,
        @NotNull TypeConge typeConge,
        @NotNull @FutureOrPresent LocalDate dateDebut,
        @NotNull LocalDate dateFin,
        @Size(max = 500) String motif
) {}