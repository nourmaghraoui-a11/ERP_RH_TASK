package com.erp.rh.recrutement;

import com.erp.rh.commun.config.SecurityConfig;
import com.erp.rh.commun.employe.Employe;
import com.erp.rh.commun.employe.EmployeRepository;
import com.erp.rh.commun.employe.RoleEmploye;
import com.erp.rh.commun.employe.StatutEmploye;
import com.erp.rh.commun.security.CurrentUserService;
import com.erp.rh.commun.security.EmployeUserDetails;
import com.erp.rh.commun.security.EmployeUserDetailsService;
import com.erp.rh.commun.security.JwtAuthenticationFilter;
import com.erp.rh.commun.security.JwtService;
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

@WebMvcTest(controllers = RecrutementController.class)
@TestPropertySource(properties = {
        "erp.security.jwt.secret=cle-secrete-de-test-erp-rh-32-caracteres-minimum",
        "erp.security.jwt.expiration-ms=3600000"
})
@Import({
        SecurityConfig.class,
        JwtService.class,
        EmployeUserDetailsService.class,
        CurrentUserService.class,
        JwtAuthenticationFilter.class
})
class RecrutementSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private EmployeRepository employeRepository;

    @MockitoBean
    private RecrutementService service;

    @Test
    void manager_peutSoumettreMaisPasApprouverNiPublier() throws Exception {
        String token = bearerPour(2L, "mgr@erp.com", RoleEmploye.MANAGER);
        when(service.soumettreOffre(1L)).thenReturn(new OffreEmploi());

        mockMvc.perform(put("/api/recrutement/offres/1/soumettre").header("Authorization", token))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/recrutement/offres/1/approuver").header("Authorization", token))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/recrutement/offres/1/publier").header("Authorization", token))
                .andExpect(status().isForbidden());
    }

    @Test
    void direction_peutApprouverEtRejeterMaisPasPublier() throws Exception {
        String token = bearerPour(3L, "dir@erp.com", RoleEmploye.DIRECTION);
        when(service.approuverOffre(eq(1L), any(), eq(3L))).thenReturn(new OffreEmploi());
        when(service.rejeterOffre(eq(1L), eq("Budget gelé"), eq(3L))).thenReturn(new OffreEmploi());

        mockMvc.perform(put("/api/recrutement/offres/1/approuver").header("Authorization", token))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/recrutement/offres/1/rejeter")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"commentaire\":\"Budget gelé\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/recrutement/offres/1/publier").header("Authorization", token))
                .andExpect(status().isForbidden());
    }

    @Test
    void rh_peutPublierMaisPasApprouver() throws Exception {
        String token = bearerPour(4L, "rh@erp.com", RoleEmploye.RH);
        when(service.publierOffre(1L)).thenReturn(new OffreEmploi());

        mockMvc.perform(put("/api/recrutement/offres/1/publier").header("Authorization", token))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/recrutement/offres/1/approuver").header("Authorization", token))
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
