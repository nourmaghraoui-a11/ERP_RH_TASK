package com.erp.rh.commun.security;

import com.erp.rh.commun.employe.RoleEmploye;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {

    public EmployeUserDetails getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof EmployeUserDetails user)) {
            throw new AccessDeniedException("Utilisateur non authentifié.");
        }
        return user;
    }

    public Long getCurrentEmployeId() {
        return getCurrentUser().getEmployeId();
    }

    public RoleEmploye getCurrentRole() {
        return getCurrentUser().getRole();
    }

    public boolean hasAnyRole(RoleEmploye... roles) {
        RoleEmploye current = getCurrentRole();
        for (RoleEmploye r : roles) {
            if (current == r) {
                return true;
            }
        }
        return false;
    }
}
