package com.erp.rh.formation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FormationServiceTest {

    @Mock
    private FormationRepository formationRepo;

    @Mock
    private InscriptionFormationRepository inscriptionRepo;

    @InjectMocks
    private FormationService service;

    private Formation formation(int placesMax) {
        Formation f = new Formation();
        f.setTitre("Spring Boot");
        f.setDateDebut(LocalDate.of(2027, 1, 10));
        f.setDateFin(LocalDate.of(2027, 1, 12));
        f.setDureeHeures(21);
        f.setPlacesMax(placesMax);
        return f;
    }

    private InscriptionFormation inscription(StatutInscription statut) {
        InscriptionFormation i = new InscriptionFormation();
        i.setFormationId(1L);
        i.setEmployeId(1L);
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
    void inscrire_refuseUnDoublon() {
        when(formationRepo.findById(1L)).thenReturn(Optional.of(formation(5)));
        when(inscriptionRepo.existsByFormationIdAndEmployeId(1L, 1L)).thenReturn(true);

        FormationException e = assertThrows(FormationException.class, () -> service.inscrire(1L, 1L));

        assertTrue(e.getMessage().contains("déjà inscrit"));
        verify(inscriptionRepo, never()).save(any());
    }

    @Test
    void inscrire_refuseSiPlusDePlaces() {
        when(formationRepo.findById(1L)).thenReturn(Optional.of(formation(2)));
        when(inscriptionRepo.existsByFormationIdAndEmployeId(1L, 3L)).thenReturn(false);
        when(inscriptionRepo.countByFormationIdAndStatutNot(1L, StatutInscription.ANNULE)).thenReturn(2L);

        FormationException e = assertThrows(FormationException.class, () -> service.inscrire(1L, 3L));

        assertTrue(e.getMessage().contains("places"));
        verify(inscriptionRepo, never()).save(any());
    }

    @Test
    void inscrire_creeUneInscriptionSiPlaceDisponible() {
        when(formationRepo.findById(1L)).thenReturn(Optional.of(formation(2)));
        when(inscriptionRepo.existsByFormationIdAndEmployeId(1L, 2L)).thenReturn(false);
        when(inscriptionRepo.countByFormationIdAndStatutNot(1L, StatutInscription.ANNULE)).thenReturn(1L);
        when(inscriptionRepo.save(any(InscriptionFormation.class))).thenAnswer(inv -> inv.getArgument(0));

        InscriptionFormation resultat = service.inscrire(1L, 2L);

        assertEquals(StatutInscription.INSCRIT, resultat.getStatut());
        assertEquals(2L, resultat.getEmployeId());
        assertEquals(1L, resultat.getFormationId());
    }

    @Test
    void terminer_changeLeStatut() {
        InscriptionFormation i = inscription(StatutInscription.INSCRIT);
        when(inscriptionRepo.findById(5L)).thenReturn(Optional.of(i));

        InscriptionFormation resultat = service.terminer(5L);

        assertEquals(StatutInscription.TERMINE, resultat.getStatut());
    }

    @Test
    void annuler_impossibleSiDejaTerminee() {
        InscriptionFormation i = inscription(StatutInscription.TERMINE);
        when(inscriptionRepo.findById(5L)).thenReturn(Optional.of(i));

        assertThrows(FormationException.class, () -> service.annuler(5L));
        assertEquals(StatutInscription.TERMINE, i.getStatut());
    }

    @Test
    void modifier_refuseSiPlacesInferieuresAuxInscrits() {
        when(formationRepo.findById(1L)).thenReturn(Optional.of(formation(5)));
        when(inscriptionRepo.countByFormationIdAndStatutNot(1L, StatutInscription.ANNULE)).thenReturn(4L);
        FormationRequest req = new FormationRequest("Spring Boot", "desc",
                LocalDate.of(2027, 1, 10), LocalDate.of(2027, 1, 12), 21, 3);

        assertThrows(FormationException.class, () -> service.modifier(1L, req));
    }
}