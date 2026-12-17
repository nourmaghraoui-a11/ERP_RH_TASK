package com.erp.rh.dossier;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "demande_modification_dossier")
public class DemandeModificationDossier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dossier_id", nullable = false)
    private Long dossierId;

    @Column(name = "employe_id", nullable = false)
    private Long employeId;

    @Column(name = "date_naissance")
    private LocalDate dateNaissance;

    @Column(length = 300)
    private String adresse;

    @Column(length = 30)
    private String telephone;

    @Column(name = "contact_urgence_nom", length = 100)
    private String contactUrgenceNom;

    @Column(name = "contact_urgence_telephone", length = 30)
    private String contactUrgenceTelephone;

    @Column(nullable = false, length = 500)
    private String motif;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private StatutModificationDossier statut = StatutModificationDossier.EN_ATTENTE;

    @Column(name = "commentaire_rh", length = 500)
    private String commentaireRh;

    @Column(name = "decide_par_id")
    private Long decideParId;

    @Column(name = "date_creation", nullable = false)
    private LocalDate dateCreation = LocalDate.now();

    @Column(name = "date_decision")
    private LocalDate dateDecision;

    public Long getId() { return id; }
    public Long getDossierId() { return dossierId; }
    public void setDossierId(Long dossierId) { this.dossierId = dossierId; }
    public Long getEmployeId() { return employeId; }
    public void setEmployeId(Long employeId) { this.employeId = employeId; }
    public LocalDate getDateNaissance() { return dateNaissance; }
    public void setDateNaissance(LocalDate dateNaissance) { this.dateNaissance = dateNaissance; }
    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }
    public String getTelephone() { return telephone; }
    public void setTelephone(String telephone) { this.telephone = telephone; }
    public String getContactUrgenceNom() { return contactUrgenceNom; }
    public void setContactUrgenceNom(String contactUrgenceNom) { this.contactUrgenceNom = contactUrgenceNom; }
    public String getContactUrgenceTelephone() { return contactUrgenceTelephone; }
    public void setContactUrgenceTelephone(String contactUrgenceTelephone) { this.contactUrgenceTelephone = contactUrgenceTelephone; }
    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }
    public StatutModificationDossier getStatut() { return statut; }
    public void setStatut(StatutModificationDossier statut) { this.statut = statut; }
    public String getCommentaireRh() { return commentaireRh; }
    public void setCommentaireRh(String commentaireRh) { this.commentaireRh = commentaireRh; }
    public Long getDecideParId() { return decideParId; }
    public void setDecideParId(Long decideParId) { this.decideParId = decideParId; }
    public LocalDate getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDate dateCreation) { this.dateCreation = dateCreation; }
    public LocalDate getDateDecision() { return dateDecision; }
    public void setDateDecision(LocalDate dateDecision) { this.dateDecision = dateDecision; }
}
