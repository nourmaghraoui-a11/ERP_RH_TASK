package com.erp.rh.dashboard;

import com.erp.rh.conges.StatutConge;
import com.erp.rh.formation.StatutInscription;

import java.util.Map;

public record DashboardResponse(
        Map<StatutConge, Long> congesParStatut,
        long totalDossiers,
        long totalFormations,
        Map<StatutInscription, Long> inscriptionsParStatut
) {}