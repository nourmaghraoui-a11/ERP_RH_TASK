package com.erp.rh.formation;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "formation")
public class Formation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String titre;

    private String description;

    @Column(name = "date_debut", nullable = false)
    private LocalDate dateDebut;

    @Column(name = "date_fin", nullable = false)
    private LocalDate dateFin;

    @Column(name = "duree_heures", nullable = false)
    private Integer dureeHeures;

    @Column(name = "places_max", nullable = false)
    private Integer placesMax;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal cout = BigDecimal.ZERO.setScale(3);

    @Column(nullable = false)
    private boolean actif = true;

    public Long getId() { return id; }
    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDate getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDate d) { this.dateDebut = d; }
    public LocalDate getDateFin() { return dateFin; }
    public void setDateFin(LocalDate d) { this.dateFin = d; }
    public Integer getDureeHeures() { return dureeHeures; }
    public void setDureeHeures(Integer d) { this.dureeHeures = d; }
    public Integer getPlacesMax() { return placesMax; }
    public void setPlacesMax(Integer p) { this.placesMax = p; }
    public BigDecimal getCout() { return cout; }
    public void setCout(BigDecimal cout) { this.cout = cout; }
    public boolean isActif() { return actif; }
    public void setActif(boolean actif) { this.actif = actif; }
}