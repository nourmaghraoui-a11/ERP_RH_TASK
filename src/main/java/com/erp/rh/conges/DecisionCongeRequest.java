package com.erp.rh.conges;

import jakarta.validation.constraints.Size;

public record DecisionCongeRequest(
        @Size(max = 500) String commentaire
) {}