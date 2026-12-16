package com.erp.rh.integration;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "tache_integration")
public class TacheIntegration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "parcours_id", nullable = false)
    private Long parcoursId;

    @Column(nullable = false, length = 150)
    private String titre;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CategorieTache categorie;

    @Column(name = "responsable_id")
    private Long responsableId;

    @Column(name = "date_echeance")
    private LocalDate dateEcheance;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutTache statut = StatutTache.A_FAIRE;

    @Column(nullable = false)
    private boolean obligatoire = true;

    @Column(name = "date_completion")
    private LocalDate dateCompletion;

    public Long getId() { return id; }
    public Long getParcoursId() { return parcoursId; }
    public void setParcoursId(Long parcoursId) { this.parcoursId = parcoursId; }
    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public CategorieTache getCategorie() { return categorie; }
    public void setCategorie(CategorieTache categorie) { this.categorie = categorie; }
    public Long getResponsableId() { return responsableId; }
    public void setResponsableId(Long responsableId) { this.responsableId = responsableId; }
    public LocalDate getDateEcheance() { return dateEcheance; }
    public void setDateEcheance(LocalDate dateEcheance) { this.dateEcheance = dateEcheance; }
    public StatutTache getStatut() { return statut; }
    public void setStatut(StatutTache statut) { this.statut = statut; }
    public boolean isObligatoire() { return obligatoire; }
    public void setObligatoire(boolean obligatoire) { this.obligatoire = obligatoire; }
    public LocalDate getDateCompletion() { return dateCompletion; }
    public void setDateCompletion(LocalDate dateCompletion) { this.dateCompletion = dateCompletion; }
}
