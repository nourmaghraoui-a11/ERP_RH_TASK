package com.erp.rh.dashboard;

import com.erp.rh.conges.DemandeCongeRepository;
import com.erp.rh.conges.StatutConge;
import com.erp.rh.dossier.DossierEmployeRepository;
import com.erp.rh.formation.FormationRepository;
import com.erp.rh.formation.InscriptionFormationRepository;
import com.erp.rh.formation.StatutInscription;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private final DemandeCongeRepository congeRepo;
    private final DossierEmployeRepository dossierRepo;
    private final FormationRepository formationRepo;
    private final InscriptionFormationRepository inscriptionRepo;

    public DashboardService(DemandeCongeRepository congeRepo,
                            DossierEmployeRepository dossierRepo,
                            FormationRepository formationRepo,
                            InscriptionFormationRepository inscriptionRepo) {
        this.congeRepo = congeRepo;
        this.dossierRepo = dossierRepo;
        this.formationRepo = formationRepo;
        this.inscriptionRepo = inscriptionRepo;
    }

    public DashboardResponse statistiques() {
        Map<StatutConge, Long> conges = new EnumMap<>(StatutConge.class);
        for (StatutConge s : StatutConge.values()) {
            conges.put(s, congeRepo.countByStatut(s));
        }

        Map<StatutInscription, Long> inscriptions = new EnumMap<>(StatutInscription.class);
        for (StatutInscription s : StatutInscription.values()) {
            inscriptions.put(s, inscriptionRepo.countByStatut(s));
        }

        return new DashboardResponse(
                conges,
                dossierRepo.count(),
                formationRepo.count(),
                inscriptions);
    }
}