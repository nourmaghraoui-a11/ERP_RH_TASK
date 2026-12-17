package com.erp.rh.frais;

import com.erp.rh.commun.employe.Employe;
import com.erp.rh.commun.employe.EmployeService;
import com.erp.rh.commun.employe.RoleEmploye;
import com.erp.rh.commun.exception.BusinessException;
import com.erp.rh.simulation.ComptabiliteSimulee;
import com.erp.rh.simulation.GestionProjetSimulee;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FraisServiceTest {

    @Mock
    private NoteFraisRepository noteRepo;
    @Mock
    private LigneFraisRepository ligneRepo;
    @Mock
    private EmployeService employeService;
    @Mock
    private GestionProjetSimulee gestionProjet;
    @Mock
    private ComptabiliteSimulee comptabilite;

    @InjectMocks
    private FraisService service;

    private NoteFrais note(Long id, Long employeId, StatutNoteFrais statut) {
        NoteFrais n = new NoteFrais();
        ReflectionTestUtils.setField(n, "id", id);
        n.setEmployeId(employeId);
        n.setStatut(statut);
        return n;
    }

    private Employe employe(Long managerId, RoleEmploye role) {
        Employe e = new Employe();
        e.setManagerId(managerId);
        e.setRole(role);
        return e;
    }

    private DecisionFraisRequest decision(Long decideurId, String commentaire) {
        return new DecisionFraisRequest(decideurId, commentaire);
    }

    @Test
    void soumettre_sansLigne_leveBusinessException() {
        when(noteRepo.findById(1L)).thenReturn(Optional.of(note(1L, 10L, StatutNoteFrais.BROUILLON)));
        when(ligneRepo.countByNoteFraisId(1L)).thenReturn(0L);

        assertThrows(BusinessException.class, () -> service.soumettre(1L));
    }

    @Test
    void ajouterLigne_auDessusDuPlafondRestauration_leveBusinessException() {
        when(noteRepo.findById(1L)).thenReturn(Optional.of(note(1L, 10L, StatutNoteFrais.BROUILLON)));
        LigneFraisRequest req = new LigneFraisRequest(LocalDate.now(), CategorieFrais.RESTAURATION,
                "Diner client", new BigDecimal("95.000"), null, null);

        assertThrows(BusinessException.class, () -> service.ajouterLigne(1L, req));
        verify(ligneRepo, never()).save(any());
    }

    @Test
    void ajouterLigne_valide_recalculeLeTotalDeLaNote() {
        NoteFrais n = note(1L, 10L, StatutNoteFrais.BROUILLON);
        when(noteRepo.findById(1L)).thenReturn(Optional.of(n));
        LigneFrais enregistree = new LigneFrais();
        enregistree.setMontant(new BigDecimal("40.000"));
        when(ligneRepo.findByNoteFraisIdOrderByDateDepenseAscIdAsc(1L)).thenReturn(List.of(enregistree));

        NoteFraisResponse reponse = service.ajouterLigne(1L, new LigneFraisRequest(
                LocalDate.now(), CategorieFrais.TRANSPORT, "Taxi aeroport", new BigDecimal("40.000"), null, null));

        assertEquals(0, new BigDecimal("40.000").compareTo(reponse.note().getMontantTotal()));
        verify(ligneRepo).save(any(LigneFrais.class));
    }

    @Test
    void ajouterLigne_surNoteSoumise_leveBusinessException() {
        when(noteRepo.findById(1L)).thenReturn(Optional.of(note(1L, 10L, StatutNoteFrais.SOUMISE)));
        LigneFraisRequest req = new LigneFraisRequest(LocalDate.now(), CategorieFrais.TRANSPORT,
                "Taxi", new BigDecimal("10.000"), null, null);

        assertThrows(BusinessException.class, () -> service.ajouterLigne(1L, req));
    }

    @Test
    void approuver_sonProprePropreNote_leveBusinessException() {
        when(noteRepo.findById(1L)).thenReturn(Optional.of(note(1L, 10L, StatutNoteFrais.SOUMISE)));

        assertThrows(BusinessException.class, () -> service.approuver(1L, decision(10L, null)));
    }

    @Test
    void approuver_parUnEmployeQuiNEstPasLeManager_leveBusinessException() {
        when(noteRepo.findById(1L)).thenReturn(Optional.of(note(1L, 10L, StatutNoteFrais.SOUMISE)));
        when(employeService.trouver(10L)).thenReturn(employe(2L, RoleEmploye.EMPLOYE));
        when(employeService.trouver(5L)).thenReturn(employe(null, RoleEmploye.EMPLOYE));

        assertThrows(BusinessException.class, () -> service.approuver(1L, decision(5L, null)));
    }

    @Test
    void approuver_parLeManager_passeEnApprouvee() {
        NoteFrais n = note(1L, 10L, StatutNoteFrais.SOUMISE);
        when(noteRepo.findById(1L)).thenReturn(Optional.of(n));
        when(employeService.trouver(10L)).thenReturn(employe(2L, RoleEmploye.EMPLOYE));
        when(employeService.trouver(2L)).thenReturn(employe(null, RoleEmploye.MANAGER));

        NoteFraisResponse reponse = service.approuver(1L, decision(2L, "OK"));

        assertEquals(StatutNoteFrais.APPROUVEE, reponse.note().getStatut());
        assertEquals(2L, reponse.note().getDecideParId());
    }

    @Test
    void refuser_sansMotif_leveBusinessException() {
        when(noteRepo.findById(1L)).thenReturn(Optional.of(note(1L, 10L, StatutNoteFrais.SOUMISE)));

        assertThrows(BusinessException.class, () -> service.refuser(1L, decision(2L, "  ")));
    }

    @Test
    void validerComptabilite_parUnNonComptable_leveBusinessException() {
        when(noteRepo.findById(7L)).thenReturn(Optional.of(note(7L, 10L, StatutNoteFrais.APPROUVEE)));
        when(employeService.trouver(3L)).thenReturn(employe(null, RoleEmploye.MANAGER));

        assertThrows(BusinessException.class, () -> service.validerComptabilite(7L, decision(3L, null)));
        verifyNoInteractions(comptabilite);
    }

    @Test
    void validerComptabilite_envoieLEcritureEtImputeLeProjet() {
        NoteFrais n = note(7L, 10L, StatutNoteFrais.APPROUVEE);
        n.setMontantTotal(new BigDecimal("120.000"));
        when(noteRepo.findById(7L)).thenReturn(Optional.of(n));
        when(employeService.trouver(3L)).thenReturn(employe(null, RoleEmploye.COMPTABILITE));
        LigneFrais ligne = new LigneFrais();
        ligne.setMontant(new BigDecimal("120.000"));
        ligne.setCodeProjet("PRJ-001");
        when(ligneRepo.findByNoteFraisIdOrderByDateDepenseAscIdAsc(7L)).thenReturn(List.of(ligne));
        when(comptabilite.comptabiliserNoteFrais(7L, 10L, new BigDecimal("120.000"))).thenReturn("ECR-TEST");

        NoteFraisResponse reponse = service.validerComptabilite(7L, decision(3L, null));

        assertEquals(StatutNoteFrais.VALIDEE, reponse.note().getStatut());
        assertEquals("ECR-TEST", reponse.note().getReferenceComptable());
        verify(gestionProjet).imputerFrais("PRJ-001", 7L, new BigDecimal("120.000"));
    }

    @Test
    void annuler_noteDejaValidee_leveBusinessException() {
        when(noteRepo.findById(1L)).thenReturn(Optional.of(note(1L, 10L, StatutNoteFrais.VALIDEE)));

        assertThrows(BusinessException.class, () -> service.annuler(1L));
    }

    @Test
    void montantARembourser_additionneLesNotesValideesNonReservees() {
        NoteFrais a = note(1L, 10L, StatutNoteFrais.VALIDEE);
        a.setMontantTotal(new BigDecimal("50.000"));
        NoteFrais b = note(2L, 10L, StatutNoteFrais.VALIDEE);
        b.setMontantTotal(new BigDecimal("70.500"));
        when(noteRepo.findByEmployeIdAndStatutAndBulletinPaieIdIsNull(10L, StatutNoteFrais.VALIDEE))
                .thenReturn(List.of(a, b));

        assertEquals(0, new BigDecimal("120.500").compareTo(service.montantARembourser(10L)));
    }
}
