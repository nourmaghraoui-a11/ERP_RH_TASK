package com.erp.rh.formation;

import jakarta.validation.constraints.Size;

public record DecisionFormationRequest(
        @Size(max = 500) String commentaire
) {}
