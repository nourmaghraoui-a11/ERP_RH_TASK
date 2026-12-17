package com.erp.rh.paie;

import jakarta.persistence.*;
import java.math.BigDecimal;

/** Informations salariales d'un employé (le dossier employé ne contient pas le salaire). */
@Entity
@Table(name = "profil_salarial")
public class ProfilSalarial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employe_id", nullable = false, unique = true)
    private Long employeId;

    @Column(name = "salaire_brut_base", nullable = false, precision = 12, scale = 3)
    private BigDecimal salaireBrutBase;

    @Column(name = "primes_fixes", nullable = false, precision = 12, scale = 3)
    private BigDecimal primesFixes = BigDecimal.ZERO;

    @Column(name = "chef_de_famille", nullable = false)
    private boolean chefDeFamille;

    @Column(name = "nombre_enfants", nullable = false)
    private int nombreEnfants;

    public Long getId() { return id; }
    public Long getEmployeId() { return employeId; }
    public void setEmployeId(Long employeId) { this.employeId = employeId; }
    public BigDecimal getSalaireBrutBase() { return salaireBrutBase; }
    public void setSalaireBrutBase(BigDecimal salaireBrutBase) { this.salaireBrutBase = salaireBrutBase; }
    public BigDecimal getPrimesFixes() { return primesFixes; }
    public void setPrimesFixes(BigDecimal primesFixes) { this.primesFixes = primesFixes; }
    public boolean isChefDeFamille() { return chefDeFamille; }
    public void setChefDeFamille(boolean chefDeFamille) { this.chefDeFamille = chefDeFamille; }
    public int getNombreEnfants() { return nombreEnfants; }
    public void setNombreEnfants(int nombreEnfants) { this.nombreEnfants = nombreEnfants; }
}
