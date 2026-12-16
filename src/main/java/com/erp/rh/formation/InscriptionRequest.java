package com.erp.rh.formation;

import jakarta.validation.constraints.NotNull;

public record InscriptionRequest(
        @NotNull Long employeId
) {}