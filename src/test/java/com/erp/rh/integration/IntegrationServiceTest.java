package com.erp.rh.integration;

import com.erp.rh.commun.employe.Employe;
import com.erp.rh.commun.employe.EmployeService;
import com.erp.rh.commun.employe.StatutEmploye;
import com.erp.rh.commun.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IntegrationServiceTest {

    @Mock
    private ParcoursIntegrationRepository parcoursRepo;

    @Mock
    private TacheIntegrationRepository tacheRepo;

    @Mock
    private EmployeService employeService;

    @InjectMocks
    private IntegrationService service;

    @Test
    void demarrer_creeParcoursEtTachesStandardEtPasseEmployeEnIntegration() {
        when(employeService.trouver(10L)).thenReturn(new Employe());
        when(employeService.trouver(2L)).thenReturn(new Employe());
        when(parcoursRepo.existsByEmployeId(10L)).thenReturn(false);
        when(parcoursRepo.save(any(ParcoursIntegration.class))).thenAnswer(inv -> inv.getArgument(0));

        ParcoursIntegrationRequest req = new ParcoursIntegrationRequest(
                10L, 2L, LocalDate.of(2026, 12, 16), LocalDate.of(2027, 1, 15),
                "Bienvenue", true
        );

        ParcoursIntegration parcours = service.demarrer(req);

        assertEquals(10L, parcours.getEmployeId());
        assertEquals(StatutIntegration.EN_COURS, parcours.getStatut());
        verify(employeService).changerStatut(10L, StatutEmploye.EN_INTEGRATION);
        verify(tacheRepo, times(5)).save(any(TacheIntegration.class));
    }

    @Test
    void terminer_avecTachesObligatoiresRestantes_leveBusinessException() {
        ParcoursIntegration parcours = new ParcoursIntegration();
        parcours.setEmployeId(10L);
        parcours.setStatut(StatutIntegration.EN_COURS);
        when(parcoursRepo.findById(1L)).thenReturn(Optional.of(parcours));
        when(tacheRepo.countByParcoursIdAndObligatoireTrueAndStatutNot(1L, StatutTache.TERMINEE)).thenReturn(2L);

        assertThrows(BusinessException.class, () -> service.terminer(1L, "OK"));
        verify(employeService, never()).changerStatut(any(), eq(StatutEmploye.ACTIF));
    }

    @Test
    void terminer_toutesTachesObligatoiresTerminees_passeEmployeActif() {
        ParcoursIntegration parcours = new ParcoursIntegration();
        parcours.setEmployeId(10L);
        parcours.setStatut(StatutIntegration.EN_COURS);
        when(parcoursRepo.findById(1L)).thenReturn(Optional.of(parcours));
        when(tacheRepo.countByParcoursIdAndObligatoireTrueAndStatutNot(1L, StatutTache.TERMINEE)).thenReturn(0L);

        ParcoursIntegration result = service.terminer(1L, "Intégration réussie");

        assertEquals(StatutIntegration.TERMINE, result.getStatut());
        assertNotNull(result.getDateFinReelle());
        verify(employeService).changerStatut(10L, StatutEmploye.ACTIF);
    }

    @Test
    void calculerProgression_calculePourcentageCorrect() {
        ParcoursIntegration parcours = new ParcoursIntegration();
        parcours.setEmployeId(10L);
        parcours.setStatut(StatutIntegration.EN_COURS);

        TacheIntegration t1 = new TacheIntegration();
        t1.setStatut(StatutTache.TERMINEE);
        t1.setObligatoire(true);

        TacheIntegration t2 = new TacheIntegration();
        t2.setStatut(StatutTache.A_FAIRE);
        t2.setObligatoire(true);

        when(parcoursRepo.findById(1L)).thenReturn(Optional.of(parcours));
        when(tacheRepo.findByParcoursIdOrderByDateEcheanceAscIdAsc(1L)).thenReturn(List.of(t1, t2));

        ProgressionIntegrationResponse prog = service.calculerProgression(1L);

        assertEquals(2, prog.totalTaches());
        assertEquals(1, prog.tachesTerminees());
        assertEquals(1, prog.tachesObligatoiresRestantes());
        assertEquals(50, prog.pourcentage());
    }
}
