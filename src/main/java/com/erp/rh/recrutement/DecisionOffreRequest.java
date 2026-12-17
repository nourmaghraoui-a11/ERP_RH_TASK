package com.erp.rh.recrutement;

import jakarta.validation.constraints.Size;

public record DecisionOffreRequest(
        @Size(max = 500) String commentaire
) {}
