package com.erp.rh.recrutement;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CandidatureRequest(
        @NotNull Long candidatId,
        @Size(max = 2000) String lettreMotivation
) {}
