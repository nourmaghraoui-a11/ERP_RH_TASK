package com.erp.rh.recrutement;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "candidature")
public class Candidature {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "offre_id", nullable = false)
    private Long offreId;

    @Column(name = "candidat_id", nullable = false)
    private Long candidatId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutCandidature statut = StatutCandidature.RECUE;

    @Column(name = "lettre_motivation", length = 2000)
    private String lettreMotivation;

    @Column(name = "commentaire_rh", length = 1000)
    private String commentaireRh;

    @Column(name = "date_candidature", nullable = false)
    private LocalDate dateCandidature = LocalDate.now();

    public Long getId() { return id; }
    public Long getOffreId() { return offreId; }
    public void setOffreId(Long offreId) { this.offreId = offreId; }
    public Long getCandidatId() { return candidatId; }
    public void setCandidatId(Long candidatId) { this.candidatId = candidatId; }
    public StatutCandidature getStatut() { return statut; }
    public void setStatut(StatutCandidature statut) { this.statut = statut; }
    public String getLettreMotivation() { return lettreMotivation; }
    public void setLettreMotivation(String lettreMotivation) { this.lettreMotivation = lettreMotivation; }
    public String getCommentaireRh() { return commentaireRh; }
    public void setCommentaireRh(String commentaireRh) { this.commentaireRh = commentaireRh; }
    public LocalDate getDateCandidature() { return dateCandidature; }
    public void setDateCandidature(LocalDate dateCandidature) { this.dateCandidature = dateCandidature; }
}
