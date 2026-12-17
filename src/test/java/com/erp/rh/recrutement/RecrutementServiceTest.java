package com.erp.rh.recrutement;

import com.erp.rh.commun.employe.Employe;
import com.erp.rh.commun.employe.EmployeService;
import com.erp.rh.commun.employe.RoleEmploye;
import com.erp.rh.commun.exception.BusinessException;
import com.erp.rh.dossier.DossierEmploye;
import com.erp.rh.dossier.DossierService;
import com.erp.rh.dossier.TypeContrat;
import com.erp.rh.integration.IntegrationService;
import com.erp.rh.integration.ParcoursIntegration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecrutementServiceTest {

    @Mock
    private OffreEmploiRepository offreRepo;
    @Mock
    private CandidatRepository candidatRepo;
    @Mock
    private CandidatureRepository candidatureRepo;
    @Mock
    private EntretienRepository entretienRepo;
    @Mock
    private EmployeService employeService;
    @Mock
    private DossierService dossierService;
    @Mock
    private IntegrationService integrationService;

    @InjectMocks
    private RecrutementService service;

    @Test
    void postuler_offreNonPubliee_leveBusinessException() {
        OffreEmploi offre = new OffreEmploi();
        offre.setStatut(StatutOffre.BROUILLON);
        when(offreRepo.findById(1L)).thenReturn(Optional.of(offre));

        assertThrows(BusinessException.class,
                () -> service.postuler(1L, new CandidatureRequest(5L, "Motivé")));
    }

    @Test
    void planifierEntretien_passeCandidatureEnStatutEntretien() {
        Candidature c = new Candidature();
        c.setOffreId(1L);
        c.setCandidatId(5L);
        c.setStatut(StatutCandidature.RECUE);
        when(candidatureRepo.findById(10L)).thenReturn(Optional.of(c));
        when(entretienRepo.save(any(Entretien.class))).thenAnswer(inv -> inv.getArgument(0));

        EntretienRequest req = new EntretienRequest(
                LocalDateTime.of(2026, 12, 20, 10, 0),
                TypeEntretien.TECHNIQUE,
                null,
                "Visio"
        );
        Entretien e = service.planifierEntretien(10L, req);

        assertEquals(StatutEntretien.PLANIFIE, e.getStatut());
        assertEquals(StatutCandidature.ENTRETIEN, c.getStatut());
    }

    @Test
    void publierOffre_sansApprobationDirection_leveBusinessException() {
        OffreEmploi offre = new OffreEmploi();
        offre.setStatut(StatutOffre.BROUILLON);
        when(offreRepo.findById(1L)).thenReturn(Optional.of(offre));

        assertThrows(BusinessException.class, () -> service.publierOffre(1L));
    }

    @Test
    void workflowOffre_soumettrePuisApprouverPuisPublier() {
        OffreEmploi offre = new OffreEmploi();
        offre.setStatut(StatutOffre.BROUILLON);
        when(offreRepo.findById(1L)).thenReturn(Optional.of(offre));

        service.soumettreOffre(1L);
        assertEquals(StatutOffre.SOUMISE, offre.getStatut());

        service.approuverOffre(1L, "Validé", 99L);
        assertEquals(StatutOffre.APPROUVEE, offre.getStatut());
        assertEquals(99L, offre.getDecideParId());

        service.publierOffre(1L);
        assertEquals(StatutOffre.PUBLIEE, offre.getStatut());
        assertNotNull(offre.getDatePublication());
    }

    @Test
    void rejeterOffre_sansMotif_leveBusinessException() {
        assertThrows(BusinessException.class, () -> service.rejeterOffre(1L, " ", 99L));
    }

    @Test
    void changerStatutCandidature_transitionInterdite_leveBusinessException() {
        Candidature c = new Candidature();
        c.setStatut(StatutCandidature.RECUE);
        when(candidatureRepo.findById(10L)).thenReturn(Optional.of(c));

        assertThrows(BusinessException.class,
                () -> service.changerStatutCandidature(10L, StatutCandidature.CONTRAT_SIGNE, null));
    }

    @Test
    void embaucher_sansContratSigne_leveBusinessException() {
        Candidature c = new Candidature();
        c.setStatut(StatutCandidature.OFFRE_ENVOYEE);
        when(candidatureRepo.findById(10L)).thenReturn(Optional.of(c));

        EmbaucheRequest req = new EmbaucheRequest(
                LocalDate.of(2027, 1, 4), null, null, RoleEmploye.EMPLOYE, false, null, null);
        assertThrows(BusinessException.class, () -> service.embaucher(10L, req));
    }

    @Test
    void embaucher_offreNonPubliee_leveBusinessExceptionSansCreerEmploye() {
        Candidature candidature = new Candidature();
        candidature.setOffreId(1L);
        candidature.setCandidatId(5L);
        candidature.setStatut(StatutCandidature.CONTRAT_SIGNE);

        when(candidatureRepo.findById(10L)).thenReturn(Optional.of(candidature));

        EmbaucheRequest req = new EmbaucheRequest(
                LocalDate.of(2027, 1, 4), null, null, RoleEmploye.EMPLOYE, false, null, null);

        for (StatutOffre statutInvalide : new StatutOffre[]{
                StatutOffre.BROUILLON, StatutOffre.SOUMISE, StatutOffre.APPROUVEE,
                StatutOffre.REJETEE, StatutOffre.SUSPENDUE, StatutOffre.POURVUE, StatutOffre.FERMEE
        }) {
            OffreEmploi offre = new OffreEmploi();
            offre.setStatut(statutInvalide);
            when(offreRepo.findById(1L)).thenReturn(Optional.of(offre));

            assertThrows(BusinessException.class, () -> service.embaucher(10L, req));
        }

        verify(employeService, never()).creer(any());
        verify(dossierService, never()).creer(any());
        verify(integrationService, never()).demarrer(any());
    }

    @Test
    void embaucher_creeEmployeDossierIntegrationEtPourvoitOffre() {
        Candidature candidature = new Candidature();
        candidature.setOffreId(1L);
        candidature.setCandidatId(5L);
        candidature.setStatut(StatutCandidature.CONTRAT_SIGNE);

        OffreEmploi offre = new OffreEmploi();
        offre.setTitre("Développeur Java");
        offre.setPoste("Développeur Backend");
        offre.setDepartement("IT");
        offre.setTypeContrat(TypeContrat.CDI);
        offre.setNombrePostes(1);
        offre.setStatut(StatutOffre.PUBLIEE);

        Candidat candidat = new Candidat();
        candidat.setNom("Martin");
        candidat.setPrenom("Alice");
        candidat.setEmail("alice.martin@gmail.com");
        candidat.setTelephone("0611223344");

        Employe employeCree = new Employe();
        employeCree.setEmail("alice.martin@erp.com");

        DossierEmploye dossierCree = new DossierEmploye();
        ParcoursIntegration parcoursCree = new ParcoursIntegration();

        when(candidatureRepo.findById(10L)).thenReturn(Optional.of(candidature));
        when(offreRepo.findById(1L)).thenReturn(Optional.of(offre));
        when(candidatRepo.findById(5L)).thenReturn(Optional.of(candidat));
        when(employeService.creer(any())).thenReturn(employeCree);
        when(dossierService.creer(any())).thenReturn(dossierCree);
        when(integrationService.demarrer(any())).thenReturn(parcoursCree);
        when(candidatureRepo.countByOffreIdAndStatut(any(), eq(StatutCandidature.EMBAUCHEE))).thenReturn(1L);

        EmbaucheRequest req = new EmbaucheRequest(
                LocalDate.of(2027, 1, 4),
                "alice.martin@erp.com",
                null,
                RoleEmploye.EMPLOYE,
                true,
                2L,
                30
        );

        EmbaucheResponse response = service.embaucher(10L, req);

        assertEquals(StatutCandidature.EMBAUCHEE, response.candidature().getStatut());
        assertEquals(StatutOffre.POURVUE, offre.getStatut());
        assertNotNull(response.employe());
        assertNotNull(response.dossier());
        assertNotNull(response.integration());
    }
}
