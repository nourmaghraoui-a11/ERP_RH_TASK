package com.erp.rh.frais;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "ligne_frais")
public class LigneFrais {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "note_frais_id", nullable = false)
    private Long noteFraisId;

    @Column(name = "date_depense", nullable = false)
    private LocalDate dateDepense;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CategorieFrais categorie;

    @Column(nullable = false, length = 300)
    private String description;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal montant;

    @Column(name = "code_projet", length = 30)
    private String codeProjet;

    @Column(length = 200)
    private String justificatif;

    public Long getId() { return id; }
    public Long getNoteFraisId() { return noteFraisId; }
    public void setNoteFraisId(Long noteFraisId) { this.noteFraisId = noteFraisId; }
    public LocalDate getDateDepense() { return dateDepense; }
    public void setDateDepense(LocalDate dateDepense) { this.dateDepense = dateDepense; }
    public CategorieFrais getCategorie() { return categorie; }
    public void setCategorie(CategorieFrais categorie) { this.categorie = categorie; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public BigDecimal getMontant() { return montant; }
    public void setMontant(BigDecimal montant) { this.montant = montant; }
    public String getCodeProjet() { return codeProjet; }
    public void setCodeProjet(String codeProjet) { this.codeProjet = codeProjet; }
    public String getJustificatif() { return justificatif; }
    public void setJustificatif(String justificatif) { this.justificatif = justificatif; }
}
