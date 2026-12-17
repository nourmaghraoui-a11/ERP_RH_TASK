package com.erp.rh.formation;

import com.erp.rh.commun.config.SecurityConfig;
import com.erp.rh.commun.employe.Employe;
import com.erp.rh.commun.employe.EmployeRepository;
import com.erp.rh.commun.employe.RoleEmploye;
import com.erp.rh.commun.employe.StatutEmploye;
import com.erp.rh.commun.security.AccessControlService;
import com.erp.rh.commun.security.CurrentUserService;
import com.erp.rh.commun.security.EmployeUserDetails;
import com.erp.rh.commun.security.EmployeUserDetailsService;
import com.erp.rh.commun.security.JwtAuthenticationFilter;
import com.erp.rh.commun.security.JwtService;
import com.erp.rh.conges.DemandeCongeRepository;
import com.erp.rh.dossier.DemandeModificationDossierRepository;
import com.erp.rh.dossier.DossierEmployeRepository;
import com.erp.rh.frais.NoteFraisRepository;
import com.erp.rh.integration.ParcoursIntegrationRepository;
import com.erp.rh.paie.BulletinPaieRepository;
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
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = FormationController.class)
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
class FormationSecurityTest {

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
    private FormationService service;

    @Test
    void employe_peutDemanderMaisPasValiderNiInscrire() throws Exception {
        String tokenEmp = bearerPour(10L, "emp@erp.com", RoleEmploye.EMPLOYE, 2L);
        when(service.demander(eq(1L), eq(10L), any())).thenReturn(new InscriptionFormation());

        mockMvc.perform(post("/api/formations/1/demandes")
                        .header("Authorization", tokenEmp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motif\":\"Montée en compétences\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(put("/api/formations/inscriptions/5/valider-manager").header("Authorization", tokenEmp))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/formations/inscriptions/5/inscrire").header("Authorization", tokenEmp))
                .andExpect(status().isForbidden());
    }

    @Test
    void manager_valideSubordonneDirectUniquement_etBloqueHorsEquipeEtInscriptionRh() throws Exception {
        String tokenMgr = bearerPour(2L, "mgr@erp.com", RoleEmploye.MANAGER, null);
        Employe sub = employe(10L, "emp@erp.com", RoleEmploye.EMPLOYE, 2L);
        Employe autre = employe(20L, "autre@erp.com", RoleEmploye.EMPLOYE, 99L);
        when(employeRepository.findById(10L)).thenReturn(Optional.of(sub));
        when(employeRepository.findById(20L)).thenReturn(Optional.of(autre));

        InscriptionFormation insSub = new InscriptionFormation();
        insSub.setEmployeId(10L);
        InscriptionFormation insAutre = new InscriptionFormation();
        insAutre.setEmployeId(20L);
        when(inscriptionRepository.findById(5L)).thenReturn(Optional.of(insSub));
        when(inscriptionRepository.findById(6L)).thenReturn(Optional.of(insAutre));
        when(service.validerParManager(eq(5L), eq(2L), any())).thenReturn(insSub);

        mockMvc.perform(put("/api/formations/inscriptions/5/valider-manager").header("Authorization", tokenMgr))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/formations/inscriptions/6/valider-manager").header("Authorization", tokenMgr))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/formations/inscriptions/5/inscrire").header("Authorization", tokenMgr))
                .andExpect(status().isForbidden());
    }

    @Test
    void rh_peutInscrireMaisPasValiderParManager() throws Exception {
        String tokenRh = bearerPour(4L, "rh@erp.com", RoleEmploye.RH, null);
        when(service.inscrireApresBudget(5L, 4L)).thenReturn(new InscriptionFormation());

        mockMvc.perform(put("/api/formations/inscriptions/5/inscrire").header("Authorization", tokenRh))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/formations/inscriptions/5/valider-manager").header("Authorization", tokenRh))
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
