package com.erp.rh.simulation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ComptabiliteSimuleeTest {

    @Mock
    private JournalEchangeService journal;
    @Mock
    private BudgetFormationRepository budgetRepo;
    @Mock
    private EngagementBudgetFormationRepository engagementRepo;

    private ComptabiliteSimulee comptabilite;

    @BeforeEach
    void setUp() {
        comptabilite = new ComptabiliteSimulee(journal, budgetRepo, engagementRepo, new BigDecimal("0.000"));
    }

    @Test
    void verifierEtEngagerBudgetFormation_disponible_engageEtTrace() {
        BudgetFormation budget = new BudgetFormation();
        budget.setAnnee(2027);
        budget.setMontantAlloue(new BigDecimal("5000.000"));
        budget.setMontantEngage(new BigDecimal("1000.000"));

        when(engagementRepo.findByInscriptionId(10L)).thenReturn(Optional.empty());
        when(budgetRepo.findByAnneeForUpdate(2027)).thenReturn(Optional.of(budget));
        when(engagementRepo.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ComptabiliteSimulee.ResultatBudgetFormation res = comptabilite.verifierEtEngagerBudgetFormation(
                10L, 1L, 5L, 2027, new BigDecimal("1500.000"));

        assertTrue(res.disponible());
        assertNotNull(res.referenceBudget());
        assertEquals(new BigDecimal("2500.000"), budget.getMontantEngage());
        verify(journal).tracer(eq(ModuleSimule.COMPTABILITE), eq(SensEchange.ENVOI),
                eq("verifier_budget_formation"), eq("INSCRIPTION-10"), anyString());
        verify(journal).tracer(eq(ModuleSimule.COMPTABILITE), eq(SensEchange.RECEPTION),
                eq("accuse_budget_formation"), eq(res.referenceBudget()), anyString());
    }

    @Test
    void verifierEtEngagerBudgetFormation_insuffisant_traceEchecEtNeDepassePasBudget() {
        BudgetFormation budget = new BudgetFormation();
        budget.setAnnee(2027);
        budget.setMontantAlloue(new BigDecimal("1000.000"));
        budget.setMontantEngage(new BigDecimal("800.000"));

        when(engagementRepo.findByInscriptionId(10L)).thenReturn(Optional.empty());
        when(budgetRepo.findByAnneeForUpdate(2027)).thenReturn(Optional.of(budget));

        ComptabiliteSimulee.ResultatBudgetFormation res = comptabilite.verifierEtEngagerBudgetFormation(
                10L, 1L, 5L, 2027, new BigDecimal("500.000"));

        assertFalse(res.disponible());
        assertNull(res.referenceBudget());
        assertEquals(new BigDecimal("800.000"), budget.getMontantEngage());
        verify(engagementRepo, never()).save(any());
        verify(journal).tracerEchec(eq(ModuleSimule.COMPTABILITE), eq(SensEchange.RECEPTION),
                eq("reponse_budget_formation"), eq("INSCRIPTION-10"), anyString(), contains("insuffisant"));
    }

    @Test
    void verifierEtEngagerBudgetFormation_idempotentSiDejaEngage() {
        EngagementBudgetFormation existant = new EngagementBudgetFormation();
        existant.setInscriptionId(10L);
        existant.setAnnee(2027);
        existant.setMontant(new BigDecimal("500.000"));
        existant.setReferenceBudget("BUD-2027-EXISTANT");
        existant.setStatut(StatutEngagement.ENGAGE);

        when(engagementRepo.findByInscriptionId(10L)).thenReturn(Optional.of(existant));

        ComptabiliteSimulee.ResultatBudgetFormation res = comptabilite.verifierEtEngagerBudgetFormation(
                10L, 1L, 5L, 2027, new BigDecimal("500.000"));

        assertTrue(res.disponible());
        assertEquals("BUD-2027-EXISTANT", res.referenceBudget());
        verify(budgetRepo, never()).findByAnneeForUpdate(anyInt());
    }

    @Test
    void libererBudgetFormation_libereUneSeuleFoisSurLaMemeAnnee() {
        EngagementBudgetFormation engagement = new EngagementBudgetFormation();
        engagement.setInscriptionId(10L);
        engagement.setAnnee(2027);
        engagement.setMontant(new BigDecimal("500.000"));
        engagement.setReferenceBudget("BUD-2027-1234");
        engagement.setStatut(StatutEngagement.ENGAGE);

        BudgetFormation budget = new BudgetFormation();
        budget.setAnnee(2027);
        budget.setMontantAlloue(new BigDecimal("2000.000"));
        budget.setMontantEngage(new BigDecimal("500.000"));

        when(engagementRepo.findByInscriptionId(10L)).thenReturn(Optional.of(engagement));
        when(budgetRepo.findByAnneeForUpdate(2027)).thenReturn(Optional.of(budget));

        comptabilite.libererBudgetFormation(10L);
        // Deuxième appel idempotent : statut est désormais LIBERE
        comptabilite.libererBudgetFormation(10L);

        assertEquals(StatutEngagement.LIBERE, engagement.getStatut());
        assertEquals(new BigDecimal("0.000"), budget.getMontantEngage());
        verify(budgetRepo, times(1)).findByAnneeForUpdate(2027);
    }
}
