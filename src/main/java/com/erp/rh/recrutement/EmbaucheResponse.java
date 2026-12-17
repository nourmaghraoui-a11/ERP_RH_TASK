package com.erp.rh.recrutement;

import com.erp.rh.commun.employe.EmployeResponse;
import com.erp.rh.dossier.DossierEmployeResponse;
import com.erp.rh.integration.ParcoursIntegrationResponse;

public record EmbaucheResponse(
        CandidatureResponse candidature,
        EmployeResponse employe,
        DossierEmployeResponse dossier,
        ParcoursIntegrationResponse integration
) {}
