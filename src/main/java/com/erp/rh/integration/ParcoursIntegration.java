package com.erp.rh.integration;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "parcours_integration")
public class ParcoursIntegration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employe_id", nullable = false, unique = true)
    private Long employeId;

    @Column(name = "tuteur_id")
    private Long tuteurId;

    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "date_fin_prevue", nullable = false)
    private LocalDate dateFinPrevue;

    @Column(name = "date_fin_reelle")
    private LocalDate dateFinReelle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutIntegration statut = StatutIntegration.EN_COURS;

    @Column(length = 1000)
    private String commentaire;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision_periode_essai", length = 20)
    private DecisionPeriodeEssai decisionPeriodeEssai;

    @Column(name = "date_evaluation_essai")
    private LocalDate dateEvaluationEssai;

    @Column(name = "evaluateur_id")
    private Long evaluateurId;

    @Column(name = "commentaire_evaluation", length = 1000)
    private String commentaireEvaluation;

    public Long getId() { return id; }
    public Long getEmployeId() { return employeId; }
    public void setEmployeId(Long employeId) { this.employeId = employeId; }
    public Long getTuteurId() { return tuteurId; }
    public void setTuteurId(Long tuteurId) { this.tuteurId = tuteurId; }
    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate dateDebut) { this.dateDebut = dateDebut; }
    public LocalDate getDateFinPrevue() { return dateFinPrevue; }
    public void setDateFinPrevue(LocalDate dateFinPrevue) { this.dateFinPrevue = dateFinPrevue; }
    public LocalDate getDateFinReelle() { return dateFinReelle; }
    public void setDateFinReelle(LocalDate dateFinReelle) { this.dateFinReelle = dateFinReelle; }
    public StatutIntegration getStatut() { return statut; }
    public void setStatut(StatutIntegration statut) { this.statut = statut; }
    public String getCommentaire() { return commentaire; }
    public void setCommentaire(String commentaire) { this.commentaire = commentaire; }
    public DecisionPeriodeEssai getDecisionPeriodeEssai() { return decisionPeriodeEssai; }
    public void setDecisionPeriodeEssai(DecisionPeriodeEssai decisionPeriodeEssai) { this.decisionPeriodeEssai = decisionPeriodeEssai; }
    public LocalDate getDateEvaluationEssai() { return dateEvaluationEssai; }
    public void setDateEvaluationEssai(LocalDate dateEvaluationEssai) { this.dateEvaluationEssai = dateEvaluationEssai; }
    public Long getEvaluateurId() { return evaluateurId; }
    public void setEvaluateurId(Long evaluateurId) { this.evaluateurId = evaluateurId; }
    public String getCommentaireEvaluation() { return commentaireEvaluation; }
    public void setCommentaireEvaluation(String commentaireEvaluation) { this.commentaireEvaluation = commentaireEvaluation; }
}
