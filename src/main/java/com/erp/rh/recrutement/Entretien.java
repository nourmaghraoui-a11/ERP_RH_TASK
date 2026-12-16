package com.erp.rh.recrutement;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "entretien")
public class Entretien {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "candidature_id", nullable = false)
    private Long candidatureId;

    @Column(name = "date_heure", nullable = false)
    private LocalDateTime dateHeure;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_entretien", nullable = false, length = 20)
    private TypeEntretien typeEntretien;

    @Column(name = "evaluateur_id")
    private Long evaluateurId;

    @Column(name = "lieu_ou_lien", length = 300)
    private String lieuOuLien;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutEntretien statut = StatutEntretien.PLANIFIE;

    private Integer note;

    @Column(name = "compte_rendu", length = 1000)
    private String compteRendu;

    public Long getId() { return id; }
    public Long getCandidatureId() { return candidatureId; }
    public void setCandidatureId(Long candidatureId) { this.candidatureId = candidatureId; }
    public LocalDateTime getDateHeure() { return dateHeure; }
    public void setDateHeure(LocalDateTime dateHeure) { this.dateHeure = dateHeure; }
    public TypeEntretien getTypeEntretien() { return typeEntretien; }
    public void setTypeEntretien(TypeEntretien typeEntretien) { this.typeEntretien = typeEntretien; }
    public Long getEvaluateurId() { return evaluateurId; }
    public void setEvaluateurId(Long evaluateurId) { this.evaluateurId = evaluateurId; }
    public String getLieuOuLien() { return lieuOuLien; }
    public void setLieuOuLien(String lieuOuLien) { this.lieuOuLien = lieuOuLien; }
    public StatutEntretien getStatut() { return statut; }
    public void setStatut(StatutEntretien statut) { this.statut = statut; }
    public Integer getNote() { return note; }
    public void setNote(Integer note) { this.note = note; }
    public String getCompteRendu() { return compteRendu; }
    public void setCompteRendu(String compteRendu) { this.compteRendu = compteRendu; }
}
