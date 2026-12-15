package com.erp.rh.dossier;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "document_employe")
public class DocumentEmploye {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "dossier_id", nullable = false)
    private Long dossierId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type_document", nullable = false)
    private TypeDocument typeDocument;

    @Column(name = "nom_fichier", nullable = false)
    private String nomFichier;

    private String chemin;

    @Column(name = "date_ajout", nullable = false)
    private LocalDate dateAjout = LocalDate.now();

    public Long getId() { return id; }
    public Long getDossierId() { return dossierId; }
    public void setDossierId(Long dossierId) { this.dossierId = dossierId; }
    public TypeDocument getTypeDocument() { return typeDocument; }
    public void setTypeDocument(TypeDocument t) { this.typeDocument = t; }
    public String getNomFichier() { return nomFichier; }
    public void setNomFichier(String nomFichier) { this.nomFichier = nomFichier; }
    public String getChemin() { return chemin; }
    public void setChemin(String chemin) { this.chemin = chemin; }
    public LocalDate getDateAjout() { return dateAjout; }
    public void setDateAjout(LocalDate d) { this.dateAjout = d; }
}