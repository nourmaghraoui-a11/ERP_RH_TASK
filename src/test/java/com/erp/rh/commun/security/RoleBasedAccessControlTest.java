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
import com.erp.rh.conges.SoldeCongeResponse;
import com.erp.rh.dossier.DemandeModificationDossierRepository;
import com.erp.rh.dossier.DossierController;
import com.erp.rh.dossier.DossierEmployeRepository;
import com.erp.rh.dossier.DossierService;
import com.erp.rh.formation.InscriptionFormationRepository;
import com.erp.rh.frais.NoteFraisRepository;
import com.erp.rh.integration.ParcoursIntegrationRepository;
import com.erp.rh.paie.BulletinPaie;
import com.erp.rh.paie.BulletinPaieRepository;
import com.erp.rh.paie.PaieController;
import com.erp.rh.paie.PaieService;
import com.erp.rh.simulation.ComptabiliteSimulee;
import com.erp.rh.simulation.GestionProjetSimulee;
import com.erp.rh.simulation.JournalEchangeService;
import com.erp.rh.simulation.SimulationController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        EmployeController.class,
        CongeController.class,
        DossierController.class,
        PaieController.class,
        SimulationController.class
})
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
class RoleBasedAccessControlTest {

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
    private CongeService congeService;
    @MockitoBean
    private DossierService dossierService;
    @MockitoBean
    private PaieService paieService;
    @MockitoBean
    private JournalEchangeService journalEchangeService;
    @MockitoBean
    private GestionProjetSimulee gestionProjetSimulee;
    @MockitoBean
    private ComptabiliteSimulee comptabiliteSimulee;

    @Test
    void employe_nePeutPasConsulterBulletinsOuDossierAutruiNiCreerEmploye() throws Exception {
        String token = bearerPour(10L, "emp@erp.com", RoleEmploye.EMPLOYE, 2L);

        mockMvc.perform(get("/api/paie/bulletins").param("employeId", "99").header("Authorization", token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/dossiers/employe/99").header("Authorization", token))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/paie/bulletins/1/valider").header("Authorization", token))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/employes")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Dupont\",\"prenom\":\"Jean\",\"email\":\"jean@erp.com\",\"poste\":\"Dev\",\"departement\":\"IT\",\"dateEmbauche\":\"2026-12-01\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void employe_peutConsulterSonSoldeEtDemanderSonPropreCongeMaisPasPourUnAutre() throws Exception {
        String token = bearerPour(10L, "emp@erp.com", RoleEmploye.EMPLOYE, 2L);
        when(congeService.solde(eq(10L), anyInt())).thenReturn(new SoldeCongeResponse(10L, 2026, 25, 5, 20));
        when(congeService.demander(any())).thenReturn(new DemandeConge());

        mockMvc.perform(get("/api/conges/solde/10").header("Authorization", token))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/conges")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeId\":10,\"typeConge\":\"ANNUEL\",\"dateDebut\":\"2026-12-20\",\"dateFin\":\"2026-12-22\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/conges")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeId\":99,\"typeConge\":\"ANNUEL\",\"dateDebut\":\"2026-12-20\",\"dateFin\":\"2026-12-22\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void manager_peutApprouverCongeSubordonneDirectMaisPasHorsEquipeNiSoiMeme() throws Exception {
        String tokenManager = bearerPour(2L, "mgr@erp.com", RoleEmploye.MANAGER, null);

        Employe subordonne = employe(10L, "emp@erp.com", RoleEmploye.EMPLOYE, 2L);
        Employe autreEquipe = employe(20L, "autre@erp.com", RoleEmploye.EMPLOYE, 99L);
        when(employeRepository.findById(10L)).thenReturn(Optional.of(subordonne));
        when(employeRepository.findById(20L)).thenReturn(Optional.of(autreEquipe));

        DemandeConge congeSub = new DemandeConge();
        congeSub.setEmployeId(10L);
        DemandeConge congeAutre = new DemandeConge();
        congeAutre.setEmployeId(20L);
        DemandeConge congeMgr = new DemandeConge();
        congeMgr.setEmployeId(2L);

        when(congeRepository.findById(100L)).thenReturn(Optional.of(congeSub));
        when(congeRepository.findById(200L)).thenReturn(Optional.of(congeAutre));
        when(congeRepository.findById(300L)).thenReturn(Optional.of(congeMgr));
        when(congeService.approuver(eq(100L), any())).thenReturn(congeSub);

        mockMvc.perform(put("/api/conges/100/approuver").header("Authorization", tokenManager))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/conges/200/approuver").header("Authorization", tokenManager))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/conges/300/approuver").header("Authorization", tokenManager))
                .andExpect(status().isForbidden());
    }

    @Test
    void comptabilite_peutValiderBulletinMaisPasCreerEmploye() throws Exception {
        String tokenCompta = bearerPour(3L, "compta@erp.com", RoleEmploye.COMPTABILITE, null);
        when(paieService.valider(1L)).thenReturn(new BulletinPaie());

        mockMvc.perform(put("/api/paie/bulletins/1/valider").header("Authorization", tokenCompta))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/employes")
                        .header("Authorization", tokenCompta)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"Dupont\",\"prenom\":\"Jean\",\"email\":\"jean@erp.com\",\"poste\":\"Dev\",\"departement\":\"IT\",\"dateEmbauche\":\"2026-12-01\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void rh_peutListerEmployesEtJournalMaisPasPayerBulletin() throws Exception {
        String tokenRh = bearerPour(4L, "rh@erp.com", RoleEmploye.RH, null);
        when(employeService.lister(null, null)).thenReturn(List.of());
        when(journalEchangeService.lister(null, null, 100)).thenReturn(List.of());

        mockMvc.perform(get("/api/employes").header("Authorization", tokenRh))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/simulation/journal").header("Authorization", tokenRh))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/paie/bulletins/1/payer").header("Authorization", tokenRh))
                .andExpect(status().isForbidden());
    }

    private String bearerPour(Long id, String email, RoleEmploye role, Long managerId) {
        Employe e = employe(id, email, role, managerId);
        when(employeRepository.findByEmail(email)).thenReturn(Optional.of(e));
        return "Bearer " + jwtService.genererToken(new EmployeUserDetails(e));
    }

    private Employe employe(Long id, String email, RoleEmploye role, Long managerId) {
        Employe e = new Employe();
        ReflectionTestUtils.setField(e, "id", id);
        e.setEmail(email);
        e.setNom("Test");
        e.setPrenom("User");
        e.setPoste("Poste");
        e.setDepartement("IT");
        e.setDateEmbauche(LocalDate.of(2026, 1, 1));
        e.setManagerId(managerId);
        e.setRole(role);
        e.setStatut(StatutEmploye.ACTIF);
        e.setMotDePasseHash("$2a$10$hash");
        return e;
    }
}
