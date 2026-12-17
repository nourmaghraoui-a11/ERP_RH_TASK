package com.erp.rh.commun.security;

import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final CurrentUserService currentUserService;

    public AuthController(AuthenticationManager authenticationManager,
                          JwtService jwtService,
                          JwtProperties jwtProperties,
                          CurrentUserService currentUserService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
        this.currentUserService = currentUserService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.email().trim().toLowerCase(), req.motDePasse())
        );
        EmployeUserDetails user = (EmployeUserDetails) auth.getPrincipal();
        String token = jwtService.genererToken(user);
        return new LoginResponse(
                token,
                "Bearer",
                jwtProperties.expirationMs(),
                user.getEmployeId(),
                user.getUsername(),
                user.getNom(),
                user.getPrenom(),
                user.getRole()
        );
    }

    @GetMapping("/me")
    public AuthUserResponse me() {
        EmployeUserDetails user = currentUserService.getCurrentUser();
        return new AuthUserResponse(
                user.getEmployeId(),
                user.getUsername(),
                user.getNom(),
                user.getPrenom(),
                user.getRole()
        );
    }
}
