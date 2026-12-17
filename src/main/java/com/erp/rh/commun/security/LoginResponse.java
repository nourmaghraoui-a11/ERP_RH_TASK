package com.erp.rh.commun.security;

import com.erp.rh.commun.employe.RoleEmploye;

public record LoginResponse(
        String token,
        String type,
        long expiresInMs,
        Long employeId,
        String email,
        String nom,
        String prenom,
        RoleEmploye role
) {}
