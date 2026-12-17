package com.erp.rh.commun.security;

import com.erp.rh.commun.employe.RoleEmploye;

public record AuthUserResponse(
        Long employeId,
        String email,
        String nom,
        String prenom,
        RoleEmploye role
) {}
