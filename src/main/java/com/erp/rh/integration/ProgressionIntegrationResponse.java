package com.erp.rh.integration;

public record ProgressionIntegrationResponse(
        Long parcoursId,
        Long employeId,
        StatutIntegration statut,
        long totalTaches,
        long tachesTerminees,
        long tachesObligatoiresRestantes,
        int pourcentage
) {}
