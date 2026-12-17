package com.erp.rh.commun.security;

import com.erp.rh.commun.config.SecurityConfig;
import com.erp.rh.commun.employe.Employe;
import com.erp.rh.commun.employe.EmployeRepository;
import com.erp.rh.commun.employe.RoleEmploye;
import com.erp.rh.commun.employe.StatutEmploye;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AuthController.class)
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
class AuthControllerSecurityTest {

    private static final String SECRET = "cle-secrete-de-test-erp-rh-32-caracteres-minimum";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private EmployeRepository employeRepository;

    @Test
    void login_identifiantsValides_retourneJwtSansMotDePasse() throws Exception {
        Employe employe = actif(1L, "alice@erp.com", RoleEmploye.RH, passwordEncoder.encode("secret123"));
        when(employeRepository.findByEmail("alice@erp.com")).thenReturn(Optional.of(employe));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alice@erp.com\",\"motDePasse\":\"secret123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.type").value("Bearer"))
                .andExpect(jsonPath("$.role").value("RH"))
                .andExpect(jsonPath("$.motDePasseHash").doesNotExist());
    }

    @Test
    void login_mauvaisMotDePasse_retourne401() throws Exception {
        Employe employe = actif(1L, "alice@erp.com", RoleEmploye.RH, passwordEncoder.encode("secret123"));
        when(employeRepository.findByEmail("alice@erp.com")).thenReturn(Optional.of(employe));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"alice@erp.com\",\"motDePasse\":\"mauvais\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void me_sansToken_retourne401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void me_avecTokenExpire_retourne401() throws Exception {
        Employe employe = actif(1L, "alice@erp.com", RoleEmploye.RH, "hash");
        JwtService expiredJwtService = new JwtService(new JwtProperties(SECRET, -1000));
        String expiredToken = expiredJwtService.genererToken(new EmployeUserDetails(employe));

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void me_avecTokenValide_retourneUtilisateur() throws Exception {
        Employe employe = actif(1L, "alice@erp.com", RoleEmploye.RH, "hash");
        when(employeRepository.findByEmail("alice@erp.com")).thenReturn(Optional.of(employe));
        String token = jwtService.genererToken(new EmployeUserDetails(employe));

        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeId").value(1))
                .andExpect(jsonPath("$.email").value("alice@erp.com"))
                .andExpect(jsonPath("$.role").value("RH"));
    }

    @Test
    void cors_preflightPourFrontendReact_estAutorise() throws Exception {
        mockMvc.perform(options("/api/auth/login")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Authorization, Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    private Employe actif(Long id, String email, RoleEmploye role, String hash) {
        Employe e = new Employe();
        ReflectionTestUtils.setField(e, "id", id);
        e.setEmail(email);
        e.setNom("Martin");
        e.setPrenom("Alice");
        e.setRole(role);
        e.setStatut(StatutEmploye.ACTIF);
        e.setMotDePasseHash(hash);
        return e;
    }
}
