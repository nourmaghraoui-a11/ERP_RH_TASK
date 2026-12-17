package com.erp.rh.conges;

import com.erp.rh.commun.employe.EmployeService;
import com.erp.rh.commun.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CongeServiceTest {

    @Mock
    private DemandeCongeRepository repository;
    @Mock
    private EmployeService employeService;

    @InjectMocks
    private CongeService service;

    @Test
    void lister_avecEmployeIdEtStatut_utiliseFiltreCombine() {
        DemandeConge d = new DemandeConge();
        when(repository.findByEmployeIdAndStatut(1L, StatutConge.APPROUVE)).thenReturn(List.of(d));

        List<DemandeConge> result = service.lister(1L, StatutConge.APPROUVE);

        assertEquals(1, result.size());
        verify(repository).findByEmployeIdAndStatut(1L, StatutConge.APPROUVE);
    }

    @Test
    void demander_soldeInsuffisant_leveCongeException() {
        DemandeConge dejaPris = new DemandeConge();
        dejaPris.setEmployeId(1L);
        dejaPris.setTypeConge(TypeConge.ANNUEL);
        dejaPris.setStatut(StatutConge.APPROUVE);
        dejaPris.setDateDebut(LocalDate.of(2026, 7, 1));
        dejaPris.setDateFin(LocalDate.of(2026, 7, 20)); // 20 jours pris

        when(repository.findByEmployeIdAndStatutAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
                any(), any(), any(), any())).thenReturn(List.of());
        when(repository.findByEmployeId(1L)).thenReturn(List.of(dejaPris));

        DemandeCongeRequest req = new DemandeCongeRequest(
                1L, TypeConge.ANNUEL, LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 10), "Vacances"
        ); // 10 jours demandés > 5 restants

        assertThrows(CongeException.class, () -> service.demander(req));
        verify(repository, never()).save(any());
    }

    @Test
    void approuver_soldeInsuffisant_leveCongeException() {
        DemandeConge dejaPris = new DemandeConge();
        dejaPris.setEmployeId(1L);
        dejaPris.setTypeConge(TypeConge.ANNUEL);
        dejaPris.setStatut(StatutConge.APPROUVE);
        dejaPris.setDateDebut(LocalDate.of(2026, 7, 1));
        dejaPris.setDateFin(LocalDate.of(2026, 7, 22)); // 22 jours pris

        DemandeConge enAttente = new DemandeConge();
        ReflectionTestUtils.setField(enAttente, "id", 2L);
        enAttente.setEmployeId(1L);
        enAttente.setTypeConge(TypeConge.ANNUEL);
        enAttente.setStatut(StatutConge.EN_ATTENTE);
        enAttente.setDateDebut(LocalDate.of(2026, 9, 1));
        enAttente.setDateFin(LocalDate.of(2026, 9, 5)); // 5 jours > 3 restants

        when(repository.findByIdForUpdate(2L)).thenReturn(Optional.of(enAttente));
        when(repository.findByEmployeIdAndStatutAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
                any(), any(), any(), any())).thenReturn(List.of());
        when(repository.findByEmployeId(1L)).thenReturn(List.of(dejaPris, enAttente));

        assertThrows(CongeException.class, () -> service.approuver(2L, "OK"));
        assertEquals(StatutConge.EN_ATTENTE, enAttente.getStatut());
    }

    @Test
    void approuver_chevauchementDetecteALApprobation_leveCongeException() {
        DemandeConge dejaApprouve = new DemandeConge();
        ReflectionTestUtils.setField(dejaApprouve, "id", 1L);
        dejaApprouve.setEmployeId(1L);
        dejaApprouve.setStatut(StatutConge.APPROUVE);

        DemandeConge enAttente = new DemandeConge();
        ReflectionTestUtils.setField(enAttente, "id", 2L);
        enAttente.setEmployeId(1L);
        enAttente.setTypeConge(TypeConge.ANNUEL);
        enAttente.setStatut(StatutConge.EN_ATTENTE);
        enAttente.setDateDebut(LocalDate.of(2026, 9, 1));
        enAttente.setDateFin(LocalDate.of(2026, 9, 5));

        when(repository.findByIdForUpdate(2L)).thenReturn(Optional.of(enAttente));
        when(repository.findByEmployeIdAndStatutAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
                1L, StatutConge.APPROUVE, enAttente.getDateFin(), enAttente.getDateDebut()))
                .thenReturn(List.of(dejaApprouve));

        assertThrows(CongeException.class, () -> service.approuver(2L, "OK"));
        assertEquals(StatutConge.EN_ATTENTE, enAttente.getStatut());
    }

    @Test
    void approuver_doubleDecision_leveCongeException() {
        DemandeConge dejaApprouve = new DemandeConge();
        ReflectionTestUtils.setField(dejaApprouve, "id", 2L);
        dejaApprouve.setStatut(StatutConge.APPROUVE);
        when(repository.findByIdForUpdate(2L)).thenReturn(Optional.of(dejaApprouve));

        assertThrows(CongeException.class, () -> service.approuver(2L, "Double validation"));
    }

    @Test
    void solde_congeAChevalSurDeuxAnnees_decoupeParAnneeCivile() {
        DemandeConge aCheval = new DemandeConge();
        aCheval.setEmployeId(1L);
        aCheval.setTypeConge(TypeConge.ANNUEL);
        aCheval.setStatut(StatutConge.APPROUVE);
        aCheval.setDateDebut(LocalDate.of(2026, 12, 28));
        aCheval.setDateFin(LocalDate.of(2027, 1, 3)); // 4 jours en 2026 + 3 jours en 2027

        when(repository.findByEmployeId(1L)).thenReturn(List.of(aCheval));

        SoldeCongeResponse solde2026 = service.solde(1L, 2026);
        SoldeCongeResponse solde2027 = service.solde(1L, 2027);

        assertEquals(4L, solde2026.joursPris());
        assertEquals(21L, solde2026.joursRestants());
        assertEquals(3L, solde2027.joursPris());
        assertEquals(22L, solde2027.joursRestants());
    }

    @Test
    void demander_employeInexistant_leveResourceNotFoundSansSauvegarde() {
        when(employeService.trouver(999L)).thenThrow(new ResourceNotFoundException("Employé introuvable : 999"));

        DemandeCongeRequest req = new DemandeCongeRequest(
                999L, TypeConge.ANNUEL, LocalDate.of(2026, 8, 1), LocalDate.of(2026, 8, 3), "Vacances"
        );

        assertThrows(ResourceNotFoundException.class, () -> service.demander(req));
        verify(repository, never()).save(any());
    }

    @Test
    void solde_employeInexistant_leveResourceNotFound() {
        when(employeService.trouver(999L)).thenThrow(new ResourceNotFoundException("Employé introuvable : 999"));

        assertThrows(ResourceNotFoundException.class, () -> service.solde(999L, 2026));
    }
}
