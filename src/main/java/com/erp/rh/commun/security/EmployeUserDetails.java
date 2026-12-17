package com.erp.rh.commun.security;

import com.erp.rh.commun.employe.Employe;
import com.erp.rh.commun.employe.RoleEmploye;
import com.erp.rh.commun.employe.StatutEmploye;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

public class EmployeUserDetails implements UserDetails {

    private final Long employeId;
    private final String email;
    private final String nom;
    private final String prenom;
    private final String motDePasseHash;
    private final RoleEmploye role;
    private final boolean actif;

    public EmployeUserDetails(Employe employe) {
        this.employeId = employe.getId();
        this.email = employe.getEmail();
        this.nom = employe.getNom();
        this.prenom = employe.getPrenom();
        this.motDePasseHash = employe.getMotDePasseHash();
        this.role = employe.getRole();
        this.actif = employe.getStatut() == StatutEmploye.ACTIF
                || employe.getStatut() == StatutEmploye.EN_INTEGRATION;
    }

    public Long getEmployeId() { return employeId; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public RoleEmploye getRole() { return role; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getPassword() { return motDePasseHash; }

    @Override
    public String getUsername() { return email; }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return actif; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return actif && motDePasseHash != null; }
}
