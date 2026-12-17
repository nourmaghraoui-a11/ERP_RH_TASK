package com.erp.rh.paie;

import com.erp.rh.commun.employe.Employe;
import com.erp.rh.commun.employe.EmployeService;
import com.erp.rh.commun.exception.BusinessException;
import com.erp.rh.commun.exception.ConflictException;
import com.erp.rh.conges.DemandeConge;
import com.erp.rh.conges.DemandeCongeRepository;
import com.erp.rh.conges.StatutConge;
import com.erp.rh.conges.TypeConge;
import com.erp.rh.frais.FraisService;
import com.erp.rh.simulation.BanqueSimulee;
import com.erp.rh.simulation.ComptabiliteSimulee;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaieServiceTest {

    // Période fixe dans le passé pour que les tests ne dépendent pas de la date du jour
    private static final int ANNEE = 2025;
    private static final int MOIS = 11;

    @Mock
    private ProfilSalarialRepository profilRepo;
    @Mock
    private BulletinPaieRepository bulletinRepo;
    @Mock
    private EmployeService employeService;
    @Mock
    private FraisService fraisService;
    @Mock
    private DemandeCongeRepository congeRepo;
    @Mock
    private ComptabiliteSimulee comptabilite;
    @Mock
    private BanqueSimulee banque;

    @Spy
    private CalculPaieService calcul = new CalculPaieService(ParametresPaie.parDefaut());

    @InjectMocks
    private PaieService service;

    private Employe employeEmbaucheEn2020() {
        Employe e = new Employe();
        e.setMatricule("EMP-1");
        e.setNom("Ben Ali");
        e.setPrenom("Sana");
        e.setDateEmbauche(LocalDate.of(2020, 1, 1));
        return e;
    }

    private ProfilSalarial profil() {
        ProfilSalarial p = new ProfilSalarial();
        p.setEmployeId(10L);
        p.setSalaireBrutBase(new BigDecimal("3000.000"));
        p.setPrimesFixes(BigDecimal.ZERO);
        p.setChefDeFamille(true);
        p.setNombreEnfants(0);
        return p;
    }

    private BulletinPaie bulletin(Long id, StatutBulletin statut) {
        BulletinPaie b = new BulletinPaie();
        ReflectionTestUtils.setField(b, "id", id);
        b.setEmployeId(10L);
        b.setAnnee(ANNEE);
        b.setMois(MOIS);
        b.setSalaireBrut(new BigDecimal("3000.000"));
        b.setChargesPatronales(new BigDecimal("497.100"));
        b.setNetAPayer(new BigDecimal("2130.399"));
        b.setStatut(statut);
        return b;
    }

    private DemandeConge conge(TypeConge type, LocalDate debut, LocalDate fin) {
        DemandeConge c = new DemandeConge();
        c.setEmployeId(10L);
        c.setTypeConge(type);
        c.setStatut(StatutConge.APPROUVE);
        c.setDateDebut(debut);
        c.setDateFin(fin);
        return c;
    }

    @Test
    void genererBulletin_deduitLesCongesSansSoldeEtAjouteLesFrais() {
        when(employeService.trouver(10L)).thenReturn(employeEmbaucheEn2020());
        when(profilRepo.findByEmployeId(10L)).thenReturn(Optional.of(profil()));
        when(bulletinRepo.existsByEmployeIdAndAnneeAndMois(10L, ANNEE, MOIS)).thenReturn(false);
        when(congeRepo.findByEmployeIdAndStatut(10L, StatutConge.APPROUVE)).thenReturn(List.of(
                conge(TypeConge.SANS_SOLDE, LocalDate.of(2025, 11, 10), LocalDate.of(2025, 11, 12)),
                conge(TypeConge.ANNUEL, LocalDate.of(2025, 11, 20), LocalDate.of(2025, 11, 25))));
        when(fraisService.montantARembourser(10L)).thenReturn(new BigDecimal("100.000"));
        when(bulletinRepo.save(any(BulletinPaie.class))).thenAnswer(inv -> inv.getArgument(0));

        BulletinPaie b = service.genererBulletin(new GenererBulletinRequest(10L, ANNEE, MOIS, null));

        assertEquals(3, b.getJoursAbsenceNonPayee());                       // seul le congé SANS_SOLDE compte
        assertEquals(0, new BigDecimal("300.000").compareTo(b.getRetenueAbsence()));
        assertEquals(0, new BigDecimal("2700.000").compareTo(b.getSalaireBrut()));
        assertEquals(0, new BigDecimal("100.000").compareTo(b.getRemboursementFrais()));
        assertEquals(0, new BigDecimal("2038.269").compareTo(b.getNetAPayer()));
        assertEquals(StatutBulletin.BROUILLON, b.getStatut());
        verify(fraisService).reserverPourPaie(eq(10L), any());
    }

    @Test
    void genererBulletin_congeSansSoldeACheval_neCompteQueLesJoursDuMois() {
        when(employeService.trouver(10L)).thenReturn(employeEmbaucheEn2020());
        when(profilRepo.findByEmployeId(10L)).thenReturn(Optional.of(profil()));
        when(bulletinRepo.existsByEmployeIdAndAnneeAndMois(10L, ANNEE, MOIS)).thenReturn(false);
        when(congeRepo.findByEmployeIdAndStatut(10L, StatutConge.APPROUVE)).thenReturn(List.of(
                conge(TypeConge.SANS_SOLDE, LocalDate.of(2025, 10, 28), LocalDate.of(2025, 11, 2))));
        when(fraisService.montantARembourser(10L)).thenReturn(BigDecimal.ZERO);
        when(bulletinRepo.save(any(BulletinPaie.class))).thenAnswer(inv -> inv.getArgument(0));

        BulletinPaie b = service.genererBulletin(new GenererBulletinRequest(10L, ANNEE, MOIS, null));

        assertEquals(2, b.getJoursAbsenceNonPayee());                       // 1er et 2 novembre uniquement
    }

    @Test
    void genererBulletin_dejaExistant_leveConflictException() {
        when(employeService.trouver(10L)).thenReturn(employeEmbaucheEn2020());
        when(profilRepo.findByEmployeId(10L)).thenReturn(Optional.of(profil()));
        when(bulletinRepo.existsByEmployeIdAndAnneeAndMois(10L, ANNEE, MOIS)).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.genererBulletin(new GenererBulletinRequest(10L, ANNEE, MOIS, null)));
        verify(bulletinRepo, never()).save(any());
    }

    @Test
    void genererBulletin_moisFutur_leveBusinessException() {
        when(employeService.trouver(10L)).thenReturn(employeEmbaucheEn2020());

        assertThrows(BusinessException.class,
                () -> service.genererBulletin(new GenererBulletinRequest(10L, 2099, 1, null)));
    }

    @Test
    void valider_envoieLEcritureALaComptabilite() {
        BulletinPaie b = bulletin(5L, StatutBulletin.BROUILLON);
        when(bulletinRepo.findById(5L)).thenReturn(Optional.of(b));
        when(comptabilite.comptabiliserPaie(eq(5L), eq(10L), eq("2025-11"), any(), any(), any()))
                .thenReturn("ECR-1");

        BulletinPaie valide = service.valider(5L);

        assertEquals(StatutBulletin.VALIDE, valide.getStatut());
        assertEquals("ECR-1", valide.getReferenceComptable());
    }

    @Test
    void payer_bulletinNonValide_leveBusinessException() {
        when(bulletinRepo.findById(5L)).thenReturn(Optional.of(bulletin(5L, StatutBulletin.BROUILLON)));

        assertThrows(BusinessException.class, () -> service.payer(5L));
        verifyNoInteractions(banque);
    }

    @Test
    void payer_ordonneLeVirementEtRembourseLesNotesDeFrais() {
        when(bulletinRepo.findById(5L)).thenReturn(Optional.of(bulletin(5L, StatutBulletin.VALIDE)));
        when(employeService.trouver(10L)).thenReturn(employeEmbaucheEn2020());
        when(banque.ordreVirement(eq(10L), eq("Sana Ben Ali"), any(), any())).thenReturn("VIR-1");

        BulletinPaie paye = service.payer(5L);

        assertEquals(StatutBulletin.PAYE, paye.getStatut());
        assertEquals("VIR-1", paye.getReferenceVirement());
        verify(fraisService).marquerRemboursees(5L);
    }

    @Test
    void supprimer_bulletinValide_leveBusinessException() {
        when(bulletinRepo.findById(5L)).thenReturn(Optional.of(bulletin(5L, StatutBulletin.VALIDE)));

        assertThrows(BusinessException.class, () -> service.supprimer(5L));
        verify(bulletinRepo, never()).delete(any());
    }

    @Test
    void supprimer_brouillon_libereLesNotesDeFrais() {
        BulletinPaie b = bulletin(5L, StatutBulletin.BROUILLON);
        when(bulletinRepo.findById(5L)).thenReturn(Optional.of(b));

        service.supprimer(5L);

        verify(fraisService).libererDeLaPaie(5L);
        verify(bulletinRepo).delete(b);
    }

    @Test
    void renvoyerACorriger_passeACorrigerAvecHistorique() {
        BulletinPaie b = bulletin(5L, StatutBulletin.BROUILLON);
        when(bulletinRepo.findById(5L)).thenReturn(Optional.of(b));

        BulletinPaie res = service.renvoyerACorriger(5L, "Heures d'absence erronées", 3L);

        assertEquals(StatutBulletin.A_CORRIGER, res.getStatut());
        assertEquals("Heures d'absence erronées", res.getCommentaireCorrection());
        assertEquals(3L, res.getDecideParId());
        assertNotNull(res.getDateDecision());
    }

    @Test
    void renvoyerACorriger_sansCommentaireOuSurValide_leveBusinessException() {
        assertThrows(BusinessException.class, () -> service.renvoyerACorriger(5L, " ", 3L));

        when(bulletinRepo.findById(5L)).thenReturn(Optional.of(bulletin(5L, StatutBulletin.VALIDE)));
        assertThrows(BusinessException.class, () -> service.renvoyerACorriger(5L, "Motif", 3L));
    }

    @Test
    void corrigerEtRegenerer_recalculeEtRepasseEnBrouillon() {
        BulletinPaie b = bulletin(5L, StatutBulletin.A_CORRIGER);
        b.setCommentaireCorrection("Prime oubliée");
        when(bulletinRepo.findById(5L)).thenReturn(Optional.of(b));
        when(profilRepo.findByEmployeId(10L)).thenReturn(Optional.of(profil()));
        when(congeRepo.findByEmployeIdAndStatut(10L, StatutConge.APPROUVE)).thenReturn(List.of());
        when(fraisService.montantARembourser(10L)).thenReturn(BigDecimal.ZERO);

        BulletinPaie res = service.corrigerEtRegenerer(5L, new BigDecimal("200.000"));

        assertEquals(StatutBulletin.BROUILLON, res.getStatut());
        assertEquals("Prime oubliée", res.getCommentaireCorrection());
        assertEquals(0, new BigDecimal("3200.000").compareTo(res.getSalaireBrut()));
        verify(fraisService).libererDeLaPaie(5L);
        verify(fraisService).reserverPourPaie(10L, 5L);
    }

    @Test
    void supprimer_aCorriger_estAutoriseEtLibereFrais() {
        BulletinPaie b = bulletin(5L, StatutBulletin.A_CORRIGER);
        when(bulletinRepo.findById(5L)).thenReturn(Optional.of(b));

        service.supprimer(5L);

        verify(fraisService).libererDeLaPaie(5L);
        verify(bulletinRepo).delete(b);
    }
}
