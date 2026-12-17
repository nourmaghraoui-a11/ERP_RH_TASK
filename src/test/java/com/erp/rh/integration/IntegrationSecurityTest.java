package com.erp.rh.integration;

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
import com.erp.rh.formation.InscriptionFormationRepository;
import com.erp.rh.frais.NoteFraisRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = IntegrationController.class)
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
class IntegrationSecurityTest {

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
    private IntegrationService service;

    @Test
    void managerDirect_peutEvaluerEssai_autreManagerEtEmployeEtRhRefuses() throws Exception {
        String tokenManagerDirect = bearerPour(2L, "mgr@erp.com", RoleEmploye.MANAGER, null);
        String tokenAutreManager = bearerPour(9L, "mgr2@erp.com", RoleEmploye.MANAGER, null);
        String tokenEmploye = bearerPour(10L, "emp@erp.com", RoleEmploye.EMPLOYE, 2L);
        String tokenRh = bearerPour(4L, "rh@erp.com", RoleEmploye.RH, null);

        Employe subordonne = employe(10L, "emp@erp.com", RoleEmploye.EMPLOYE, 2L);
        when(employeRepository.findById(10L)).thenReturn(Optional.of(subordonne));

        ParcoursIntegration parcours = new ParcoursIntegration();
        parcours.setEmployeId(10L);
        when(integrationRepository.findById(1L)).thenReturn(Optional.of(parcours));
        when(service.evaluerPeriodeEssai(eq(1L), any(), eq(2L))).thenReturn(parcours);

        String body = "{\"decision\":\"VALIDEE\",\"commentaire\":\"Confirmé\"}";

        mockMvc.perform(put("/api/integrations/1/evaluer-essai")
                        .header("Authorization", tokenManagerDirect)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/integrations/1/evaluer-essai")
                        .header("Authorization", tokenAutreManager)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/integrations/1/evaluer-essai")
                        .header("Authorization", tokenEmploye)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/integrations/1/evaluer-essai")
                        .header("Authorization", tokenRh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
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
