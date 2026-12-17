package com.erp.rh.commun.security;

import com.erp.rh.commun.config.SecurityConfig;
import com.erp.rh.commun.employe.Employe;
import com.erp.rh.commun.employe.EmployeController;
import com.erp.rh.commun.employe.EmployeRepository;
import com.erp.rh.commun.employe.EmployeService;
import com.erp.rh.commun.employe.RoleEmploye;
import com.erp.rh.commun.employe.StatutEmploye;
import com.erp.rh.conges.CongeController;
import com.erp.rh.conges.CongeService;
import com.erp.rh.conges.DemandeConge;
import com.erp.rh.conges.DemandeCongeRepository;
import com.erp.rh.conges.StatutConge;
import com.erp.rh.conges.TypeConge;
import com.erp.rh.dossier.DemandeModificationDossierRepository;
import com.erp.rh.dossier.DossierEmployeRepository;
import com.erp.rh.formation.InscriptionFormationRepository;
import com.erp.rh.frais.NoteFraisRepository;
import com.erp.rh.integration.ParcoursIntegrationRepository;
import com.erp.rh.paie.BulletinPaie;
import com.erp.rh.paie.BulletinPaieRepository;
import com.erp.rh.paie.PaieController;
import com.erp.rh.paie.PaieService;
import com.erp.rh.paie.StatutBulletin;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {EmployeController.class, PaieController.class, CongeController.class})
@TestPropertySource(properties = {
        "erp.security.jwt.secret=cle-secrete-de-test-erp-rh-32-caracteres-minimum",
        "erp.security.jwt.expiration-ms=3600000"
})
@Import({
        SecurityConfig.class,
        JwtService.class,
        EmployeUserDetailsService.class,
        CurrentUserService.class,
        AccessControlService.class,
        JwtAuthenticationFilter.class
})
class DtoResponseSerializationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private EmployeRepository employeRepository;
    @MockitoBean
    private DemandeCongeRepository congeRepository;
    @MockitoBean
    private DossierEmployeRepository dossierRepository;
    @MockitoBean
    private DemandeModificationDossierRepository demandeModificationDossierRepository;
    @MockitoBean
    private InscriptionFormationRepository inscriptionRepository;
    @MockitoBean
    private NoteFraisRepository noteFraisRepository;
    @MockitoBean
    private BulletinPaieRepository bulletinRepository;
    @MockitoBean
    private ParcoursIntegrationRepository integrationRepository;

    @MockitoBean
    private EmployeService employeService;
    @MockitoBean
    private PaieService paieService;
    @MockitoBean
    private CongeService congeService;

    @Test
    void employeResponse_individuelEtListe_exclutMotDePasseHash() throws Exception {
        Employe rh = employe(4L, "rh@erp.com", RoleEmploye.RH);
        String token = bearer(rh);

        when(employeService.trouver(4L)).thenReturn(rh);
        when(employeService.lister(null, null)).thenReturn(List.of(rh));

        mockMvc.perform(get("/api/employes/4").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(4))
                .andExpect(jsonPath("$.email").value("rh@erp.com"))
                .andExpect(jsonPath("$.motDePasseHash").doesNotExist());

        mockMvc.perform(get("/api/employes").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(4))
                .andExpect(jsonPath("$[0].motDePasseHash").doesNotExist());
    }

    @Test
    void bulletinPaieResponse_individuelEtListe_exclutChampsInternesAudit() throws Exception {
        Employe compta = employe(3L, "compta@erp.com", RoleEmploye.COMPTABILITE);
        String token = bearer(compta);

        BulletinPaie b = new BulletinPaie();
        ReflectionTestUtils.setField(b, "id", 10L);
        b.setEmployeId(4L);
        b.setAnnee(2026);
        b.setMois(12);
        b.setSalaireBase(new BigDecimal("3000.000"));
        b.setPrimesFixes(BigDecimal.ZERO.setScale(3));
        b.setPrimeExceptionnelle(BigDecimal.ZERO.setScale(3));
        b.setJoursAbsenceNonPayee(0);
        b.setRetenueAbsence(BigDecimal.ZERO.setScale(3));
        b.setSalaireBrut(new BigDecimal("3000.000"));
        b.setCnssSalarie(new BigDecimal("275.400"));
        b.setIrpp(new BigDecimal("400.000"));
        b.setCss(new BigDecimal("20.000"));
        b.setRemboursementFrais(BigDecimal.ZERO.setScale(3));
        b.setNetAPayer(new BigDecimal("2304.600"));
        b.setChargesPatronales(new BigDecimal("497.100"));
        b.setCoutEmployeur(new BigDecimal("3497.100"));
        b.setStatut(StatutBulletin.A_CORRIGER);
        b.setCommentaireCorrection("Prime manquante");
        b.setDecideParId(3L);
        b.setDateDecision(LocalDate.of(2026, 12, 17));

        when(paieService.trouver(10L)).thenReturn(b);
        when(paieService.lister(null, null, null, null)).thenReturn(List.of(b));

        mockMvc.perform(get("/api/paie/bulletins/10").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.commentaireCorrection").value("Prime manquante"))
                .andExpect(jsonPath("$.decideParId").doesNotExist())
                .andExpect(jsonPath("$.dateDecision").doesNotExist());

        mockMvc.perform(get("/api/paie/bulletins").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10))
                .andExpect(jsonPath("$[0].decideParId").doesNotExist());
    }

    @Test
    void demandeCongeResponse_individuelEtListe_conserveContratJson() throws Exception {
        Employe rh = employe(4L, "rh@erp.com", RoleEmploye.RH);
        String token = bearer(rh);

        DemandeConge d = new DemandeConge();
        ReflectionTestUtils.setField(d, "id", 20L);
        d.setEmployeId(4L);
        d.setTypeConge(TypeConge.ANNUEL);
        d.setDateDebut(LocalDate.of(2026, 12, 20));
        d.setDateFin(LocalDate.of(2026, 12, 22));
        d.setMotif("Congés");
        d.setStatut(StatutConge.EN_ATTENTE);

        when(congeService.trouver(20L)).thenReturn(d);
        when(congeService.lister(null, null)).thenReturn(List.of(d));

        mockMvc.perform(get("/api/conges/20").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(20))
                .andExpect(jsonPath("$.typeConge").value("ANNUEL"))
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"));

        mockMvc.perform(get("/api/conges").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(20));
    }

    private String bearer(Employe e) {
        when(employeRepository.findByEmail(e.getEmail())).thenReturn(Optional.of(e));
        return "Bearer " + jwtService.genererToken(new EmployeUserDetails(e));
    }

    private Employe employe(Long id, String email, RoleEmploye role) {
        Employe e = new Employe();
        ReflectionTestUtils.setField(e, "id", id);
        e.setMatricule("EMP-" + id);
        e.setEmail(email);
        e.setNom("Test");
        e.setPrenom("User");
        e.setPoste("Poste");
        e.setDepartement("IT");
        e.setDateEmbauche(LocalDate.of(2026, 1, 1));
        e.setRole(role);
        e.setStatut(StatutEmploye.ACTIF);
        e.setMotDePasseHash("$2a$10$secret");
        return e;
    }
}
