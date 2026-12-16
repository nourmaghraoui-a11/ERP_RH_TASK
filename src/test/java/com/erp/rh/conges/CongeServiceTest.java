package com.erp.rh.conges;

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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CongeServiceTest {

    @Mock
    private DemandeCongeRepository repository;

    @InjectMocks
    private CongeService service;

    private DemandeCongeRequest requete(LocalDate debut, LocalDate fin) {
        return new DemandeCongeRequest(1L, TypeConge.ANNUEL, debut, fin, "Vacances");
    }

    private DemandeConge demande(TypeConge type, StatutConge statut, LocalDate debut, LocalDate fin) {
        DemandeConge d = new DemandeConge();
        d.setEmployeId(1L);
        d.setTypeConge(type);
        d.setStatut(statut);
        d.setDateDebut(debut);
        d.setDateFin(fin);
        return d;
    }

    @Test
    void demander_refuseSiDateFinAvantDateDebut() {
        DemandeCongeRequest req = requete(LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 28));

        CongeException e = assertThrows(CongeException.class, () -> service.demander(req));

        assertTrue(e.getMessage().contains("date de fin"));
        verify(repository, never()).save(any());
    }

    @Test
    void demander_refuseSiChevauchementAvecCongeApprouve() {
        DemandeCongeRequest req = requete(LocalDate.of(2026, 12, 28), LocalDate.of(2026, 12, 31));
        DemandeConge existant = demande(TypeConge.ANNUEL, StatutConge.APPROUVE,
                LocalDate.of(2026, 12, 30), LocalDate.of(2027, 1, 5));
        when(repository.findByEmployeIdAndStatutAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
                anyLong(), any(), any(), any())).thenReturn(List.of(existant));

        CongeException e = assertThrows(CongeException.class, () -> service.demander(req));

        assertTrue(e.getMessage().contains("existe déjà"));
        verify(repository, never()).save(any());
    }

    @Test
    void demander_creeUneDemandeEnAttente() {
        DemandeCongeRequest req = requete(LocalDate.of(2026, 12, 28), LocalDate.of(2026, 12, 31));
        when(repository.findByEmployeIdAndStatutAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
                anyLong(), any(), any(), any())).thenReturn(List.of());
        when(repository.save(any(DemandeConge.class))).thenAnswer(inv -> inv.getArgument(0));

        DemandeConge resultat = service.demander(req);

        assertEquals(StatutConge.EN_ATTENTE, resultat.getStatut());
        assertEquals(1L, resultat.getEmployeId());
        assertEquals(TypeConge.ANNUEL, resultat.getTypeConge());
    }

    @Test
    void approuver_changeLeStatutEtEnregistreLeCommentaire() {
        DemandeConge d = demande(TypeConge.ANNUEL, StatutConge.EN_ATTENTE,
                LocalDate.of(2026, 12, 28), LocalDate.of(2026, 12, 31));
        when(repository.findById(1L)).thenReturn(Optional.of(d));

        DemandeConge resultat = service.approuver(1L, "OK");

        assertEquals(StatutConge.APPROUVE, resultat.getStatut());
        assertEquals("OK", resultat.getCommentaireManager());
    }

    @Test
    void refuser_impossibleSiDemandeDejaTraitee() {
        DemandeConge d = demande(TypeConge.ANNUEL, StatutConge.APPROUVE,
                LocalDate.of(2026, 12, 28), LocalDate.of(2026, 12, 31));
        when(repository.findById(1L)).thenReturn(Optional.of(d));

        assertThrows(CongeException.class, () -> service.refuser(1L, "Non"));
        assertEquals(StatutConge.APPROUVE, d.getStatut());
    }

    @Test
    void trouver_lanceUneExceptionSiIntrouvable() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(CongeIntrouvableException.class, () -> service.trouver(99L));
    }

    @Test
    void solde_compteSeulementLesCongesAnnuelsApprouvesDeLAnnee() {
        List<DemandeConge> demandes = List.of(
                // compte : 4 jours
                demande(TypeConge.ANNUEL, StatutConge.APPROUVE,
                        LocalDate.of(2026, 12, 28), LocalDate.of(2026, 12, 31)),
                // ignoré : maladie
                demande(TypeConge.MALADIE, StatutConge.APPROUVE,
                        LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 5)),
                // ignoré : en attente
                demande(TypeConge.ANNUEL, StatutConge.EN_ATTENTE,
                        LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 10)),
                // ignoré : autre année
                demande(TypeConge.ANNUEL, StatutConge.APPROUVE,
                        LocalDate.of(2025, 8, 1), LocalDate.of(2025, 8, 10))
        );
        when(repository.findByEmployeId(1L)).thenReturn(demandes);

        SoldeCongeResponse solde = service.solde(1L, 2026);

        assertEquals(25, solde.joursAcquis());
        assertEquals(4, solde.joursPris());
        assertEquals(21, solde.joursRestants());
    }
}