package com.erp.rh.simulation;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "engagement_budget_formation")
public class EngagementBudgetFormation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "inscription_id", nullable = false, unique = true)
    private Long inscriptionId;

    @Column(nullable = false)
    private Integer annee;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal montant;

    @Column(name = "reference_budget", nullable = false, length = 50)
    private String referenceBudget;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutEngagement statut = StatutEngagement.ENGAGE;

    @Column(name = "date_engagement", nullable = false)
    private LocalDate dateEngagement = LocalDate.now();

    @Column(name = "date_liberation")
    private LocalDate dateLiberation;

    public Long getId() { return id; }
    public Long getInscriptionId() { return inscriptionId; }
    public void setInscriptionId(Long inscriptionId) { this.inscriptionId = inscriptionId; }
    public Integer getAnnee() { return annee; }
    public void setAnnee(Integer annee) { this.annee = annee; }
    public BigDecimal getMontant() { return montant; }
    public void setMontant(BigDecimal montant) { this.montant = montant; }
    public String getReferenceBudget() { return referenceBudget; }
    public void setReferenceBudget(String referenceBudget) { this.referenceBudget = referenceBudget; }
    public StatutEngagement getStatut() { return statut; }
    public void setStatut(StatutEngagement statut) { this.statut = statut; }
    public LocalDate getDateEngagement() { return dateEngagement; }
    public void setDateEngagement(LocalDate dateEngagement) { this.dateEngagement = dateEngagement; }
    public LocalDate getDateLiberation() { return dateLiberation; }
    public void setDateLiberation(LocalDate dateLiberation) { this.dateLiberation = dateLiberation; }
}
