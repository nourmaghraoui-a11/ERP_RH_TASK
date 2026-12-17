package com.erp.rh.commun.security;

import com.erp.rh.commun.employe.Employe;
import com.erp.rh.commun.employe.RoleEmploye;
import com.erp.rh.commun.employe.StatutEmploye;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "cle-secrete-de-test-erp-rh-32-caracteres-minimum";

    @Test
    void genererEtValiderToken_valide() {
        JwtService jwtService = new JwtService(new JwtProperties(SECRET, 60_000));
        Employe employe = creerEmploye(7L, "rh@erp.com", RoleEmploye.RH, StatutEmploye.ACTIF);
        EmployeUserDetails user = new EmployeUserDetails(employe);

        String token = jwtService.genererToken(user);

        assertTrue(jwtService.estValide(token));
        assertEquals("rh@erp.com", jwtService.extraireEmail(token));
        assertEquals(7L, jwtService.extraireEmployeId(token));
        assertEquals(RoleEmploye.RH, jwtService.extraireRole(token));
    }

    @Test
    void tokenExpire_estInvalide() {
        JwtService jwtService = new JwtService(new JwtProperties(SECRET, -1000));
        Employe employe = creerEmploye(7L, "rh@erp.com", RoleEmploye.RH, StatutEmploye.ACTIF);
        String token = jwtService.genererToken(new EmployeUserDetails(employe));

        assertFalse(jwtService.estValide(token));
    }

    @Test
    void tokenFalsifie_estInvalide() {
        JwtService jwtService = new JwtService(new JwtProperties(SECRET, 60_000));
        assertFalse(jwtService.estValide("eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJhQGIuY29tIn0.signature-invalide"));
    }

    private Employe creerEmploye(Long id, String email, RoleEmploye role, StatutEmploye statut) {
        Employe e = new Employe();
        ReflectionTestUtils.setField(e, "id", id);
        e.setEmail(email);
        e.setNom("Test");
        e.setPrenom("User");
        e.setRole(role);
        e.setStatut(statut);
        e.setMotDePasseHash("$2a$10$hash");
        return e;
    }
}
