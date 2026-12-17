package com.erp.rh.simulation;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "journal_echange")
public class JournalEchange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ModuleSimule module;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SensEchange sens;

    @Column(nullable = false, length = 80)
    private String operation;

    @Column(length = 100)
    private String reference;

    @Column(length = 2000)
    private String contenu;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutEchange statut = StatutEchange.SUCCES;

    @Column(name = "message_erreur", length = 500)
    private String messageErreur;

    @Column(name = "date_echange", nullable = false)
    private LocalDateTime dateEchange = LocalDateTime.now();

    public Long getId() { return id; }
    public ModuleSimule getModule() { return module; }
    public void setModule(ModuleSimule module) { this.module = module; }
    public SensEchange getSens() { return sens; }
    public void setSens(SensEchange sens) { this.sens = sens; }
    public String getOperation() { return operation; }
    public void setOperation(String operation) { this.operation = operation; }
    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }
    public String getContenu() { return contenu; }
    public void setContenu(String contenu) { this.contenu = contenu; }
    public StatutEchange getStatut() { return statut; }
    public void setStatut(StatutEchange statut) { this.statut = statut; }
    public String getMessageErreur() { return messageErreur; }
    public void setMessageErreur(String messageErreur) { this.messageErreur = messageErreur; }
    public LocalDateTime getDateEchange() { return dateEchange; }
    public void setDateEchange(LocalDateTime dateEchange) { this.dateEchange = dateEchange; }
}
