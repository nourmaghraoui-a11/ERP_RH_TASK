package com.erp.rh.simulation;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "budget_formation")
public class BudgetFormation {

    @Id
    private Integer annee;

    @Column(name = "montant_alloue", nullable = false, precision = 12, scale = 3)
    private BigDecimal montantAlloue = BigDecimal.ZERO.setScale(3);

    @Column(name = "montant_engage", nullable = false, precision = 12, scale = 3)
    private BigDecimal montantEngage = BigDecimal.ZERO.setScale(3);

    public Integer getAnnee() { return annee; }
    public void setAnnee(Integer annee) { this.annee = annee; }
    public BigDecimal getMontantAlloue() { return montantAlloue; }
    public void setMontantAlloue(BigDecimal montantAlloue) { this.montantAlloue = montantAlloue; }
    public BigDecimal getMontantEngage() { return montantEngage; }
    public void setMontantEngage(BigDecimal montantEngage) { this.montantEngage = montantEngage; }
}
