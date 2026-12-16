package com.erp.rh.formation;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "inscription_formation")
public class InscriptionFormation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "formation_id", nullable = false)
    private Long formationId;

    @Column(name = "employe_id", nullable = false)
    private Long employeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private StatutInscription statut = StatutInscription.INSCRIT;

    @Column(name = "date_inscription", nullable = false)
    private LocalDate dateInscription = LocalDate.now();

    public Long getId() { return id; }
    public Long getFormationId() { return formationId; }
    public void setFormationId(Long f) { this.formationId = f; }
    public Long getEmployeId() { return employeId; }
    public void setEmployeId(Long e) { this.employeId = e; }
    public StatutInscription getStatut() { return statut; }
    public void setStatut(StatutInscription s) { this.statut = s; }
    public LocalDate getDateInscription() { return dateInscription; }
    public void setDateInscription(LocalDate d) { this.dateInscription = d; }
}