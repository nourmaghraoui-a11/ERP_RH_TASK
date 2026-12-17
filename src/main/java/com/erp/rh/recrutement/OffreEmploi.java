package com.erp.rh.recrutement;

import com.erp.rh.dossier.TypeContrat;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "offre_emploi")
public class OffreEmploi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String titre;

    @Column(nullable = false, length = 2000)
    private String description;

    @Column(nullable = false, length = 100)
    private String poste;

    @Column(nullable = false, length = 100)
    private String departement;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_contrat", nullable = false, length = 30)
    private TypeContrat typeContrat;

    @Column(length = 150)
    private String lieu;

    @Column(name = "salaire_min", precision = 12, scale = 2)
    private BigDecimal salaireMin;

    @Column(name = "salaire_max", precision = 12, scale = 2)
    private BigDecimal salaireMax;

    @Column(name = "nombre_postes", nullable = false)
    private int nombrePostes = 1;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutOffre statut = StatutOffre.BROUILLON;

    @Column(name = "responsable_id")
    private Long responsableId;

    @Column(name = "date_publication")
    private LocalDate datePublication;

    @Column(name = "date_cloture")
    private LocalDate dateCloture;

    @Column(name = "date_creation", nullable = false)
    private LocalDate dateCreation = LocalDate.now();

    @Column(name = "commentaire_direction", length = 500)
    private String commentaireDirection;

    @Column(name = "date_soumission")
    private LocalDate dateSoumission;

    @Column(name = "date_decision_direction")
    private LocalDate dateDecisionDirection;

    @Column(name = "decide_par_id")
    private Long decideParId;

    public Long getId() { return id; }
    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getPoste() { return poste; }
    public void setPoste(String poste) { this.poste = poste; }
    public String getDepartement() { return departement; }
    public void setDepartement(String departement) { this.departement = departement; }
    public TypeContrat getTypeContrat() { return typeContrat; }
    public void setTypeContrat(TypeContrat typeContrat) { this.typeContrat = typeContrat; }
    public String getLieu() { return lieu; }
    public void setLieu(String lieu) { this.lieu = lieu; }
    public BigDecimal getSalaireMin() { return salaireMin; }
    public void setSalaireMin(BigDecimal salaireMin) { this.salaireMin = salaireMin; }
    public BigDecimal getSalaireMax() { return salaireMax; }
    public void setSalaireMax(BigDecimal salaireMax) { this.salaireMax = salaireMax; }
    public int getNombrePostes() { return nombrePostes; }
    public void setNombrePostes(int nombrePostes) { this.nombrePostes = nombrePostes; }
    public StatutOffre getStatut() { return statut; }
    public void setStatut(StatutOffre statut) { this.statut = statut; }
    public Long getResponsableId() { return responsableId; }
    public void setResponsableId(Long responsableId) { this.responsableId = responsableId; }
    public LocalDate getDatePublication() { return datePublication; }
    public void setDatePublication(LocalDate datePublication) { this.datePublication = datePublication; }
    public LocalDate getDateCloture() { return dateCloture; }
    public void setDateCloture(LocalDate dateCloture) { this.dateCloture = dateCloture; }
    public LocalDate getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDate dateCreation) { this.dateCreation = dateCreation; }
    public String getCommentaireDirection() { return commentaireDirection; }
    public void setCommentaireDirection(String commentaireDirection) { this.commentaireDirection = commentaireDirection; }
    public LocalDate getDateSoumission() { return dateSoumission; }
    public void setDateSoumission(LocalDate dateSoumission) { this.dateSoumission = dateSoumission; }
    public LocalDate getDateDecisionDirection() { return dateDecisionDirection; }
    public void setDateDecisionDirection(LocalDate dateDecisionDirection) { this.dateDecisionDirection = dateDecisionDirection; }
    public Long getDecideParId() { return decideParId; }
    public void setDecideParId(Long decideParId) { this.decideParId = decideParId; }
}
