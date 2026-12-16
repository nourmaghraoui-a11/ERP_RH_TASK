package com.erp.rh.recrutement;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record EvaluationEntretienRequest(
        @Min(0) @Max(20) Integer note,
        @Size(max = 1000) String compteRendu
) {}
