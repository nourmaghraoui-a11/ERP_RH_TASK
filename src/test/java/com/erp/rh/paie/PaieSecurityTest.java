package com.erp.rh.paie;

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
import com.erp.rh.integration.ParcoursIntegrationRepository;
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

@WebMvcTest(controllers = PaieController.class)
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
class PaieSecurityTest {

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
    private PaieService service;

    @Test
    void comptabilite_peutRenvoyerACorrigerMaisPasCorriger() throws Exception {
        String tokenCompta = bearerPour(3L, "compta@erp.com", RoleEmploye.COMPTABILITE);
        when(service.renvoyerACorriger(eq(1L), eq("Erreur retenue"), eq(3L))).thenReturn(new BulletinPaie());

        mockMvc.perform(put("/api/paie/bulletins/1/a-corriger")
                        .header("Authorization", tokenCompta)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"commentaire\":\"Erreur retenue\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/paie/bulletins/1/corriger").header("Authorization", tokenCompta))
                .andExpect(status().isForbidden());
    }

    @Test
    void rh_peutCorrigerMaisPasRenvoyerACorriger() throws Exception {
        String tokenRh = bearerPour(4L, "rh@erp.com", RoleEmploye.RH);
        when(service.corrigerEtRegenerer(eq(1L), any())).thenReturn(new BulletinPaie());

        mockMvc.perform(put("/api/paie/bulletins/1/corriger").header("Authorization", tokenRh))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/paie/bulletins/1/a-corriger")
                        .header("Authorization", tokenRh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"commentaire\":\"Erreur retenue\"}"))
                .andExpect(status().isForbidden());
    }

    private String bearerPour(Long id, String email, RoleEmploye role) {
        Employe e = new Employe();
        ReflectionTestUtils.setField(e, "id", id);
        e.setEmail(email);
        e.setNom("Test");
        e.setPrenom("User");
        e.setPoste("Poste");
        e.setDepartement("IT");
        e.setDateEmbauche(LocalDate.of(2026, 1, 1));
        e.setRole(role);
        e.setStatut(StatutEmploye.ACTIF);
        e.setMotDePasseHash("$2a$10$hash");
        when(employeRepository.findByEmail(email)).thenReturn(Optional.of(e));
        return "Bearer " + jwtService.genererToken(new EmployeUserDetails(e));
    }
}
