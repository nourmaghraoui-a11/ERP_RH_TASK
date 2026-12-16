package com.erp.rh.recrutement;

import com.erp.rh.commun.employe.Employe;
import com.erp.rh.dossier.DossierEmploye;
import com.erp.rh.integration.ParcoursIntegration;

public record EmbaucheResponse(
        Candidature candidature,
        Employe employe,
        DossierEmploye dossier,
        ParcoursIntegration integration
) {}
