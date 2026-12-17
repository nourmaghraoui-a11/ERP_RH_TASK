package com.erp.rh.frais;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Décision (approbation, refus ou validation) prise par un manager, le RH ou la comptabilité. */
public record DecisionFraisRequest(
        @NotNull Long decideurId,
        @Size(max = 500) String commentaire
) {}
