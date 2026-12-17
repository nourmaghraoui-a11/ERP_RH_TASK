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
    private StatutInscription statut = StatutInscription.DEMANDEE;

    @Column(name = "date_inscription", nullable = false)
    private LocalDate dateInscription = LocalDate.now();

    @Column(name = "motif_demande", length = 500)
    private String motifDemande;

    @Column(name = "commentaire_decision", length = 500)
    private String commentaireDecision;

    @Column(name = "decide_par_id")
    private Long decideParId;

    @Column(name = "date_decision")
    private LocalDate dateDecision;

    @Column(name = "reference_budget", length = 50)
    private String referenceBudget;

    public Long getId() { return id; }
    public Long getFormationId() { return formationId; }
    public void setFormationId(Long f) { this.formationId = f; }
    public Long getEmployeId() { return employeId; }
    public void setEmployeId(Long e) { this.employeId = e; }
    public StatutInscription getStatut() { return statut; }
    public void setStatut(StatutInscription s) { this.statut = s; }
    public LocalDate getDateInscription() { return dateInscription; }
    public void setDateInscription(LocalDate d) { this.dateInscription = d; }
    public String getMotifDemande() { return motifDemande; }
    public void setMotifDemande(String motifDemande) { this.motifDemande = motifDemande; }
    public String getCommentaireDecision() { return commentaireDecision; }
    public void setCommentaireDecision(String commentaireDecision) { this.commentaireDecision = commentaireDecision; }
    public Long getDecideParId() { return decideParId; }
    public void setDecideParId(Long decideParId) { this.decideParId = decideParId; }
    public LocalDate getDateDecision() { return dateDecision; }
    public void setDateDecision(LocalDate dateDecision) { this.dateDecision = dateDecision; }
    public String getReferenceBudget() { return referenceBudget; }
    public void setReferenceBudget(String referenceBudget) { this.referenceBudget = referenceBudget; }
}
