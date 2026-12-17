package com.erp.rh.dossier;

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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DossierServiceTest {

    @Mock
    private DossierEmployeRepository dossierRepo;
    @Mock
    private DocumentEmployeRepository documentRepo;
    @Mock
    private DemandeModificationDossierRepository demandeRepo;
    @Mock
    private JustificatifModificationDossierRepository justificatifRepo;
    @Mock
    private EmployeService employeService;

    @InjectMocks
    private DossierService service;

    @Test
    void soumettreModification_dossierDunAutreEmploye_leveDossierException() {
        DossierEmploye dossier = dossier(1L, 10L);
        when(dossierRepo.findById(1L)).thenReturn(Optional.of(dossier));

        DemandeModificationRequest req = new DemandeModificationRequest(
                null, "Nouvelle adresse", null, null, null, "Déménagement", List.of());

        assertThrows(DossierException.class, () -> service.soumettreModification(1L, 99L, req));
        verify(demandeRepo, never()).save(any());
    }

    @Test
    void soumettreModification_demandeDejaEnCours_leveDossierException() {
        DossierEmploye dossier = dossier(1L, 10L);
        when(dossierRepo.findById(1L)).thenReturn(Optional.of(dossier));
        when(demandeRepo.existsByDossierIdAndStatutIn(eq(1L), any())).thenReturn(true);

        DemandeModificationRequest req = new DemandeModificationRequest(
                null, "Nouvelle adresse", null, null, null, "Déménagement", List.of());

        assertThrows(DossierException.class, () -> service.soumettreModification(1L, 10L, req));
    }

    @Test
    void soumettreModification_cheminTraverse_leveDossierException() {
        DossierEmploye dossier = dossier(1L, 10L);
        when(dossierRepo.findById(1L)).thenReturn(Optional.of(dossier));
        when(demandeRepo.existsByDossierIdAndStatutIn(eq(1L), any())).thenReturn(false);
        when(demandeRepo.save(any())).thenAnswer(inv -> {
            DemandeModificationDossier d = inv.getArgument(0);
            ReflectionTestUtils.setField(d, "id", 5L);
            return d;
        });

        DemandeModificationRequest req = new DemandeModificationRequest(
                null, "Nouvelle adresse", null, null, null, "Déménagement",
                List.of(new DocumentRequest(TypeDocument.AUTRE, "justif.pdf", "../secret/justif.pdf")));

        assertThrows(DossierException.class, () -> service.soumettreModification(1L, 10L, req));
    }

    @Test
    void validerModification_appliqueUniquementChampsNonNullEtRattacheJustificatifs() {
        DossierEmploye dossier = dossier(1L, 10L);
        dossier.setAdresse("Ancienne adresse");
        dossier.setTelephone("0600000000");

        DemandeModificationDossier demande = new DemandeModificationDossier();
        ReflectionTestUtils.setField(demande, "id", 5L);
        demande.setDossierId(1L);
        demande.setEmployeId(10L);
        demande.setAdresse("12 Rue des Lilas");
        demande.setTelephone(null); // non modifié
        demande.setStatut(StatutModificationDossier.EN_ATTENTE);

        JustificatifModificationDossier justif = new JustificatifModificationDossier();
        justif.setDemandeId(5L);
        justif.setTypeDocument(TypeDocument.AUTRE);
        justif.setNomFichier("justif_domicile.pdf");
        justif.setChemin("dossiers/10/justif_domicile.pdf");

        when(demandeRepo.findById(5L)).thenReturn(Optional.of(demande));
        when(dossierRepo.findById(1L)).thenReturn(Optional.of(dossier));
        when(justificatifRepo.findByDemandeIdOrderByIdAsc(5L)).thenReturn(List.of(justif));

        DemandeModificationResponse res = service.validerModification(5L, "Conforme", 4L);

        assertEquals(StatutModificationDossier.VALIDEE, res.demande().getStatut());
        assertEquals("12 Rue des Lilas", dossier.getAdresse());
        assertEquals("0600000000", dossier.getTelephone()); // non écrasé par null
        verify(documentRepo, times(1)).save(any(DocumentEmploye.class));
    }

    @Test
    void workflowComplementPuisRefus_transitionsControlees() {
        DossierEmploye dossier = dossier(1L, 10L);
        DemandeModificationDossier demande = new DemandeModificationDossier();
        ReflectionTestUtils.setField(demande, "id", 5L);
        demande.setDossierId(1L);
        demande.setEmployeId(10L);
        demande.setAdresse("Nouvelle adresse");
        demande.setMotif("Déménagement");
        demande.setStatut(StatutModificationDossier.EN_ATTENTE);

        when(demandeRepo.findById(5L)).thenReturn(Optional.of(demande));
        when(justificatifRepo.findByDemandeIdOrderByIdAsc(5L)).thenReturn(List.of());

        service.demanderComplement(5L, "Justificatif illisible", 4L);
        assertEquals(StatutModificationDossier.COMPLEMENT_DEMANDE, demande.getStatut());

        // Impossible de valider tant que l'employé n'a pas complété
        assertThrows(DossierException.class, () -> service.validerModification(5L, "OK", 4L));

        service.completerDemande(5L, 10L, new ComplementDossierRequest("Voici la version nette", List.of()));
        assertEquals(StatutModificationDossier.EN_ATTENTE, demande.getStatut());

        service.refuserModification(5L, "Document non recevable", 4L);
        assertEquals(StatutModificationDossier.REFUSEE, demande.getStatut());
        assertNull(dossier.getAdresse());

        // Transition terminale interdite
        assertThrows(DossierException.class, () -> service.validerModification(5L, "OK", 4L));
    }

    @Test
    void creer_employeInexistant_leveResourceNotFoundSansSauvegarde() {
        when(employeService.trouver(999L)).thenThrow(new ResourceNotFoundException("Employé introuvable : 999"));

        DossierRequest req = new DossierRequest(
                999L, null, null, null, null, null, "Dev", "IT", LocalDate.of(2026, 1, 1), TypeContrat.CDI);

        assertThrows(ResourceNotFoundException.class, () -> service.creer(req));
        verify(dossierRepo, never()).save(any());
    }

    @Test
    void trouverParEmploye_employeInexistant_leveResourceNotFound() {
        when(employeService.trouver(999L)).thenThrow(new ResourceNotFoundException("Employé introuvable : 999"));

        assertThrows(ResourceNotFoundException.class, () -> service.trouverParEmploye(999L));
    }

    private DossierEmploye dossier(Long id, Long employeId) {
        DossierEmploye d = new DossierEmploye();
        ReflectionTestUtils.setField(d, "id", id);
        d.setEmployeId(employeId);
        d.setDateEmbauche(LocalDate.of(2026, 1, 1));
        return d;
    }
}
