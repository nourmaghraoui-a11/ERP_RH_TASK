package com.erp.rh.formation;

import com.erp.rh.commun.employe.Employe;
import com.erp.rh.commun.employe.EmployeService;
import com.erp.rh.simulation.ComptabiliteSimulee;
import com.erp.rh.simulation.ComptabiliteSimulee.ResultatBudgetFormation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FormationServiceTest {

    @Mock
    private FormationRepository formationRepo;
    @Mock
    private InscriptionFormationRepository inscriptionRepo;
    @Mock
    private EmployeService employeService;
    @Mock
    private ComptabiliteSimulee comptabilite;

    @InjectMocks
    private FormationService service;

    private Formation formation(int placesMax, BigDecimal cout) {
        Formation f = new Formation();
        ReflectionTestUtils.setField(f, "id", 1L);
        f.setTitre("Spring Boot");
        f.setDateDebut(LocalDate.of(2027, 1, 10));
        f.setDateFin(LocalDate.of(2027, 1, 12));
        f.setDureeHeures(21);
        f.setPlacesMax(placesMax);
        f.setCout(cout);
        f.setActif(true);
        return f;
    }

    private InscriptionFormation inscription(StatutInscription statut) {
        InscriptionFormation i = new InscriptionFormation();
        ReflectionTestUtils.setField(i, "id", 5L);
        i.setFormationId(1L);
        i.setEmployeId(10L);
        i.setStatut(statut);
        return i;
    }

    @Test
    void creer_refuseSiDateFinAvantDateDebut() {
        FormationRequest req = new FormationRequest("Java", "desc",
                LocalDate.of(2027, 1, 12), LocalDate.of(2027, 1, 10), 10, 5);

        assertThrows(FormationException.class, () -> service.creer(req));
        verify(formationRepo, never()).save(any());
    }

    @Test
    void trouver_lanceUneExceptionSiIntrouvable() {
        when(formationRepo.findById(99L)).thenReturn(Optional.empty());
        assertThrows(FormationIntrouvableException.class, () -> service.trouver(99L));
    }

    @Test
    void demander_refuseDoublonEtCreeStatutDemandee() {
        when(formationRepo.findById(1L)).thenReturn(Optional.of(formation(5, new BigDecimal("500.000"))));
        when(employeService.trouver(10L)).thenReturn(new Employe());
        when(inscriptionRepo.existsByFormationIdAndEmployeIdAndStatutIn(eq(1L), eq(10L), any()))
                .thenReturn(false)
                .thenReturn(true);
        when(inscriptionRepo.save(any(InscriptionFormation.class))).thenAnswer(inv -> inv.getArgument(0));

        InscriptionFormation created = service.demander(1L, 10L, "Besoin projet");
        assertEquals(StatutInscription.DEMANDEE, created.getStatut());

        assertThrows(FormationException.class, () -> service.demander(1L, 10L, "Doublon"));
    }

    @Test
    void inscrireApresBudget_verrouilleFormationEtEngageBudgetSurAnneeDebut() {
        Formation f = formation(3, new BigDecimal("1200.000"));
        InscriptionFormation i = inscription(StatutInscription.VALIDEE_MANAGER);

        when(inscriptionRepo.findById(5L)).thenReturn(Optional.of(i));
        when(formationRepo.findByIdForUpdate(1L)).thenReturn(Optional.of(f));
        when(inscriptionRepo.countByFormationIdAndStatutIn(eq(1L), any())).thenReturn(1L);
        when(comptabilite.verifierEtEngagerBudgetFormation(5L, 1L, 10L, 2027, new BigDecimal("1200.000")))
                .thenReturn(new ResultatBudgetFormation(true, "BUD-2027-AA11", "OK"));

        InscriptionFormation res = service.inscrireApresBudget(5L, 4L);

        assertEquals(StatutInscription.INSCRIT, res.getStatut());
        assertEquals("BUD-2027-AA11", res.getReferenceBudget());
        verify(formationRepo).findByIdForUpdate(1L);
    }

    @Test
    void inscrireApresBudget_budgetInsuffisant_passeARefuseeAvecMotif() {
        Formation f = formation(3, new BigDecimal("1200.000"));
        InscriptionFormation i = inscription(StatutInscription.VALIDEE_MANAGER);

        when(inscriptionRepo.findById(5L)).thenReturn(Optional.of(i));
        when(formationRepo.findByIdForUpdate(1L)).thenReturn(Optional.of(f));
        when(inscriptionRepo.countByFormationIdAndStatutIn(eq(1L), any())).thenReturn(0L);
        when(comptabilite.verifierEtEngagerBudgetFormation(5L, 1L, 10L, 2027, new BigDecimal("1200.000")))
                .thenReturn(new ResultatBudgetFormation(false, null, "Budget formation insuffisant"));

        InscriptionFormation res = service.inscrireApresBudget(5L, 4L);

        assertEquals(StatutInscription.REFUSEE, res.getStatut());
        assertEquals("Budget formation insuffisant", res.getCommentaireDecision());
    }

    @Test
    void inscrireApresBudget_sansValidationManager_leveFormationException() {
        InscriptionFormation i = inscription(StatutInscription.DEMANDEE);
        when(inscriptionRepo.findById(5L)).thenReturn(Optional.of(i));

        assertThrows(FormationException.class, () -> service.inscrireApresBudget(5L, 4L));
        verify(comptabilite, never()).verifierEtEngagerBudgetFormation(any(), any(), any(), anyInt(), any());
    }

    @Test
    void inscrireApresBudget_placesEpuisees_leveFormationExceptionSansEngagerBudget() {
        Formation f = formation(2, new BigDecimal("500.000"));
        InscriptionFormation i = inscription(StatutInscription.VALIDEE_MANAGER);

        when(inscriptionRepo.findById(5L)).thenReturn(Optional.of(i));
        when(formationRepo.findByIdForUpdate(1L)).thenReturn(Optional.of(f));
        when(inscriptionRepo.countByFormationIdAndStatutIn(eq(1L), any())).thenReturn(2L);

        assertThrows(FormationException.class, () -> service.inscrireApresBudget(5L, 4L));
        verify(comptabilite, never()).verifierEtEngagerBudgetFormation(any(), any(), any(), anyInt(), any());
    }

    @Test
    void annuler_inscriptionInscrite_libereBudgetEtPasseAAnnule() {
        InscriptionFormation i = inscription(StatutInscription.INSCRIT);
        when(inscriptionRepo.findById(5L)).thenReturn(Optional.of(i));

        InscriptionFormation res = service.annuler(5L);

        assertEquals(StatutInscription.ANNULE, res.getStatut());
        verify(comptabilite).libererBudgetFormation(5L);
        assertThrows(FormationException.class, () -> service.annuler(5L));
    }

    @Test
    void supprimer_avecInscriptions_desactiveLogiquementAuLieuDeSupprimer() {
        Formation f = formation(5, BigDecimal.ZERO);
        when(formationRepo.findById(1L)).thenReturn(Optional.of(f));
        when(inscriptionRepo.existsByFormationId(1L)).thenReturn(true);

        service.supprimer(1L);

        assertFalse(f.isActif());
        verify(formationRepo, never()).delete(any());
    }

    @Test
    void modifier_refuseSiPlacesInferieuresAuxInscrits() {
        when(formationRepo.findById(1L)).thenReturn(Optional.of(formation(5, BigDecimal.ZERO)));
        when(inscriptionRepo.countByFormationIdAndStatutIn(eq(1L), any())).thenReturn(4L);
        FormationRequest req = new FormationRequest("Spring Boot", "desc",
                LocalDate.of(2027, 1, 10), LocalDate.of(2027, 1, 12), 21, 3);

        assertThrows(FormationException.class, () -> service.modifier(1L, req));
    }
}
