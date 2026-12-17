package com.erp.rh.commun.security;

import com.erp.rh.commun.employe.RoleEmploye;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Service
public class JwtService {

    private final JwtProperties properties;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
    }

    public String genererToken(EmployeUserDetails user) {
        Date maintenant = new Date();
        Date expiration = new Date(maintenant.getTime() + properties.expirationMs());
        return Jwts.builder()
                .subject(user.getUsername())
                .claim("uid", user.getEmployeId())
                .claim("role", user.getRole().name())
                .issuedAt(maintenant)
                .expiration(expiration)
                .signWith(cleSignature())
                .compact();
    }

    public Claims extraireClaims(String token) {
        return Jwts.parser()
                .verifyWith(cleSignature())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extraireEmail(String token) {
        return extraireClaims(token).getSubject();
    }

    public Long extraireEmployeId(String token) {
        return extraireClaims(token).get("uid", Long.class);
    }

    public RoleEmploye extraireRole(String token) {
        return RoleEmploye.valueOf(extraireClaims(token).get("role", String.class));
    }

    public boolean estValide(String token) {
        try {
            Claims claims = extraireClaims(token);
            return claims.getExpiration() != null && claims.getExpiration().after(new Date());
        } catch (Exception e) {
            return false;
        }
    }

    private SecretKey cleSignature() {
        String secret = properties.secret();
        if (secret == null || secret.length() < 32) {
            throw new IllegalStateException(
                    "La clé JWT (erp.security.jwt.secret / JWT_SECRET) doit être configurée avec au moins 32 caractères.");
        }
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
