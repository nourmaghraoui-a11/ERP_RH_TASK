package com.erp.rh.frais;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "note_frais")
public class NoteFrais {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employe_id", nullable = false)
    private Long employeId;

    @Column(nullable = false, length = 150)
    private String titre;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutNoteFrais statut = StatutNoteFrais.BROUILLON;

    @Column(name = "montant_total", nullable = false, precision = 12, scale = 3)
    private BigDecimal montantTotal = BigDecimal.ZERO.setScale(3);

    @Column(name = "date_creation", nullable = false)
    private LocalDate dateCreation = LocalDate.now();

    @Column(name = "date_soumission")
    private LocalDate dateSoumission;

    @Column(name = "decide_par_id")
    private Long decideParId;

    @Column(name = "date_decision")
    private LocalDate dateDecision;

    @Column(name = "commentaire_decision", length = 500)
    private String commentaireDecision;

    @Column(name = "valide_par_id")
    private Long validePar;

    @Column(name = "date_validation")
    private LocalDate dateValidation;

    @Column(name = "reference_comptable", length = 50)
    private String referenceComptable;

    /** Renseigné quand la note est réservée par un bulletin de paie (remboursement en paie). */
    @Column(name = "bulletin_paie_id")
    private Long bulletinPaieId;

    @Column(name = "date_remboursement")
    private LocalDate dateRemboursement;

    public Long getId() { return id; }
    public Long getEmployeId() { return employeId; }
    public void setEmployeId(Long employeId) { this.employeId = employeId; }
    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }
    public StatutNoteFrais getStatut() { return statut; }
    public void setStatut(StatutNoteFrais statut) { this.statut = statut; }
    public BigDecimal getMontantTotal() { return montantTotal; }
    public void setMontantTotal(BigDecimal montantTotal) { this.montantTotal = montantTotal; }
    public LocalDate getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDate dateCreation) { this.dateCreation = dateCreation; }
    public LocalDate getDateSoumission() { return dateSoumission; }
    public void setDateSoumission(LocalDate dateSoumission) { this.dateSoumission = dateSoumission; }
    public Long getDecideParId() { return decideParId; }
    public void setDecideParId(Long decideParId) { this.decideParId = decideParId; }
    public LocalDate getDateDecision() { return dateDecision; }
    public void setDateDecision(LocalDate dateDecision) { this.dateDecision = dateDecision; }
    public String getCommentaireDecision() { return commentaireDecision; }
    public void setCommentaireDecision(String commentaireDecision) { this.commentaireDecision = commentaireDecision; }
    public Long getValidePar() { return validePar; }
    public void setValidePar(Long validePar) { this.validePar = validePar; }
    public LocalDate getDateValidation() { return dateValidation; }
    public void setDateValidation(LocalDate dateValidation) { this.dateValidation = dateValidation; }
    public String getReferenceComptable() { return referenceComptable; }
    public void setReferenceComptable(String referenceComptable) { this.referenceComptable = referenceComptable; }
    public Long getBulletinPaieId() { return bulletinPaieId; }
    public void setBulletinPaieId(Long bulletinPaieId) { this.bulletinPaieId = bulletinPaieId; }
    public LocalDate getDateRemboursement() { return dateRemboursement; }
    public void setDateRemboursement(LocalDate dateRemboursement) { this.dateRemboursement = dateRemboursement; }
}
