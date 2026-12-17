package com.erp.rh.dossier;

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
import com.erp.rh.formation.InscriptionFormationRepository;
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
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = DossierController.class)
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
class DossierSecurityTest {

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
    private DossierService service;

    @Test
    void employe_peutSoumettreSurSonDossierMaisPasSurAutruiNiValiderNiPutDirect() throws Exception {
        String tokenEmp = bearerPour(10L, "emp@erp.com", RoleEmploye.EMPLOYE, 2L);

        DossierEmploye monDossier = new DossierEmploye();
        ReflectionTestUtils.setField(monDossier, "id", 1L);
        monDossier.setEmployeId(10L);

        DossierEmploye autreDossier = new DossierEmploye();
        ReflectionTestUtils.setField(autreDossier, "id", 2L);
        autreDossier.setEmployeId(20L);

        when(dossierRepository.findById(1L)).thenReturn(Optional.of(monDossier));
        when(dossierRepository.findById(2L)).thenReturn(Optional.of(autreDossier));
        when(service.soumettreModification(eq(1L), eq(10L), any()))
                .thenReturn(DemandeModificationResponse.depuis(new DemandeModificationDossier(), List.of()));

        String body = "{\"adresse\":\"12 Rue de Paris\",\"motif\":\"Déménagement\"}";

        mockMvc.perform(post("/api/dossiers/1/demandes-modification")
                        .header("Authorization", tokenEmp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/dossiers/2/demandes-modification")
                        .header("Authorization", tokenEmp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/dossiers/demandes-modification/5/valider").header("Authorization", tokenEmp))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/dossiers/1")
                        .header("Authorization", tokenEmp)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"employeId\":10,\"poste\":\"Dev\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void manager_lectureSeuleSurSubordonneDirectUniquement_bloqueHorsEquipeEtValidation() throws Exception {
        String tokenMgr = bearerPour(2L, "mgr@erp.com", RoleEmploye.MANAGER, null);
        Employe sub = employe(10L, "emp@erp.com", RoleEmploye.EMPLOYE, 2L);
        Employe autre = employe(20L, "autre@erp.com", RoleEmploye.EMPLOYE, 99L);
        when(employeRepository.findById(10L)).thenReturn(Optional.of(sub));
        when(employeRepository.findById(20L)).thenReturn(Optional.of(autre));

        DemandeModificationDossier demandeSub = new DemandeModificationDossier();
        demandeSub.setEmployeId(10L);
        DemandeModificationDossier demandeAutre = new DemandeModificationDossier();
        demandeAutre.setEmployeId(20L);
        when(demandeModificationDossierRepository.findById(5L)).thenReturn(Optional.of(demandeSub));
        when(demandeModificationDossierRepository.findById(6L)).thenReturn(Optional.of(demandeAutre));
        when(service.trouverDemande(5L)).thenReturn(DemandeModificationResponse.depuis(demandeSub, List.of()));

        mockMvc.perform(get("/api/dossiers/demandes-modification/5").header("Authorization", tokenMgr))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/dossiers/demandes-modification/6").header("Authorization", tokenMgr))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/dossiers/demandes-modification/5/valider").header("Authorization", tokenMgr))
                .andExpect(status().isForbidden());
    }

    @Test
    void rh_peutValiderEtRefuserDemandeModification() throws Exception {
        String tokenRh = bearerPour(4L, "rh@erp.com", RoleEmploye.RH, null);
        when(service.validerModification(eq(5L), any(), eq(4L)))
                .thenReturn(DemandeModificationResponse.depuis(new DemandeModificationDossier(), List.of()));
        when(service.refuserModification(eq(5L), eq("Non conforme"), eq(4L)))
                .thenReturn(DemandeModificationResponse.depuis(new DemandeModificationDossier(), List.of()));

        mockMvc.perform(put("/api/dossiers/demandes-modification/5/valider").header("Authorization", tokenRh))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/dossiers/demandes-modification/5/refuser")
                        .header("Authorization", tokenRh)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"commentaire\":\"Non conforme\"}"))
                .andExpect(status().isOk());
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
