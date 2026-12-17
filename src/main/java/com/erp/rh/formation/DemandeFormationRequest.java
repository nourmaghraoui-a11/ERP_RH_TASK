package com.erp.rh.formation;

import jakarta.validation.constraints.Size;

public record DemandeFormationRequest(
        @Size(max = 500) String motif
) {}
