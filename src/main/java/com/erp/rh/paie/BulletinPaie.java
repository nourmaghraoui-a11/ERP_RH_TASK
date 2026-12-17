package com.erp.rh.paie;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "bulletin_paie")
public class BulletinPaie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employe_id", nullable = false)
    private Long employeId;

    @Column(nullable = false)
    private int annee;

    @Column(nullable = false)
    private int mois;

    @Column(name = "salaire_base", nullable = false, precision = 12, scale = 3)
    private BigDecimal salaireBase;

    @Column(name = "primes_fixes", nullable = false, precision = 12, scale = 3)
    private BigDecimal primesFixes;

    @Column(name = "prime_exceptionnelle", nullable = false, precision = 12, scale = 3)
    private BigDecimal primeExceptionnelle;

    @Column(name = "jours_absence_non_payee", nullable = false)
    private int joursAbsenceNonPayee;

    @Column(name = "retenue_absence", nullable = false, precision = 12, scale = 3)
    private BigDecimal retenueAbsence;

    @Column(name = "salaire_brut", nullable = false, precision = 12, scale = 3)
    private BigDecimal salaireBrut;

    @Column(name = "cnss_salarie", nullable = false, precision = 12, scale = 3)
    private BigDecimal cnssSalarie;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal irpp;

    @Column(nullable = false, precision = 12, scale = 3)
    private BigDecimal css;

    @Column(name = "remboursement_frais", nullable = false, precision = 12, scale = 3)
    private BigDecimal remboursementFrais;

    @Column(name = "net_a_payer", nullable = false, precision = 12, scale = 3)
    private BigDecimal netAPayer;

    @Column(name = "charges_patronales", nullable = false, precision = 12, scale = 3)
    private BigDecimal chargesPatronales;

    @Column(name = "cout_employeur", nullable = false, precision = 12, scale = 3)
    private BigDecimal coutEmployeur;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatutBulletin statut = StatutBulletin.BROUILLON;

    @Column(name = "reference_comptable", length = 50)
    private String referenceComptable;

    @Column(name = "reference_virement", length = 50)
    private String referenceVirement;

    @Column(name = "date_generation", nullable = false)
    private LocalDate dateGeneration = LocalDate.now();

    @Column(name = "date_paiement")
    private LocalDate datePaiement;

    @Column(name = "commentaire_correction", length = 500)
    private String commentaireCorrection;

    @Column(name = "decide_par_id")
    private Long decideParId;

    @Column(name = "date_decision")
    private LocalDate dateDecision;

    public Long getId() { return id; }
    public Long getEmployeId() { return employeId; }
    public void setEmployeId(Long employeId) { this.employeId = employeId; }
    public int getAnnee() { return annee; }
    public void setAnnee(int annee) { this.annee = annee; }
    public int getMois() { return mois; }
    public void setMois(int mois) { this.mois = mois; }
    public BigDecimal getSalaireBase() { return salaireBase; }
    public void setSalaireBase(BigDecimal salaireBase) { this.salaireBase = salaireBase; }
    public BigDecimal getPrimesFixes() { return primesFixes; }
    public void setPrimesFixes(BigDecimal primesFixes) { this.primesFixes = primesFixes; }
    public BigDecimal getPrimeExceptionnelle() { return primeExceptionnelle; }
    public void setPrimeExceptionnelle(BigDecimal p) { this.primeExceptionnelle = p; }
    public int getJoursAbsenceNonPayee() { return joursAbsenceNonPayee; }
    public void setJoursAbsenceNonPayee(int j) { this.joursAbsenceNonPayee = j; }
    public BigDecimal getRetenueAbsence() { return retenueAbsence; }
    public void setRetenueAbsence(BigDecimal retenueAbsence) { this.retenueAbsence = retenueAbsence; }
    public BigDecimal getSalaireBrut() { return salaireBrut; }
    public void setSalaireBrut(BigDecimal salaireBrut) { this.salaireBrut = salaireBrut; }
    public BigDecimal getCnssSalarie() { return cnssSalarie; }
    public void setCnssSalarie(BigDecimal cnssSalarie) { this.cnssSalarie = cnssSalarie; }
    public BigDecimal getIrpp() { return irpp; }
    public void setIrpp(BigDecimal irpp) { this.irpp = irpp; }
    public BigDecimal getCss() { return css; }
    public void setCss(BigDecimal css) { this.css = css; }
    public BigDecimal getRemboursementFrais() { return remboursementFrais; }
    public void setRemboursementFrais(BigDecimal r) { this.remboursementFrais = r; }
    public BigDecimal getNetAPayer() { return netAPayer; }
    public void setNetAPayer(BigDecimal netAPayer) { this.netAPayer = netAPayer; }
    public BigDecimal getChargesPatronales() { return chargesPatronales; }
    public void setChargesPatronales(BigDecimal c) { this.chargesPatronales = c; }
    public BigDecimal getCoutEmployeur() { return coutEmployeur; }
    public void setCoutEmployeur(BigDecimal coutEmployeur) { this.coutEmployeur = coutEmployeur; }
    public StatutBulletin getStatut() { return statut; }
    public void setStatut(StatutBulletin statut) { this.statut = statut; }
    public String getReferenceComptable() { return referenceComptable; }
    public void setReferenceComptable(String r) { this.referenceComptable = r; }
    public String getReferenceVirement() { return referenceVirement; }
    public void setReferenceVirement(String r) { this.referenceVirement = r; }
    public LocalDate getDateGeneration() { return dateGeneration; }
    public void setDateGeneration(LocalDate dateGeneration) { this.dateGeneration = dateGeneration; }
    public LocalDate getDatePaiement() { return datePaiement; }
    public void setDatePaiement(LocalDate datePaiement) { this.datePaiement = datePaiement; }
    public String getCommentaireCorrection() { return commentaireCorrection; }
    public void setCommentaireCorrection(String commentaireCorrection) { this.commentaireCorrection = commentaireCorrection; }
    public Long getDecideParId() { return decideParId; }
    public void setDecideParId(Long decideParId) { this.decideParId = decideParId; }
    public LocalDate getDateDecision() { return dateDecision; }
    public void setDateDecision(LocalDate dateDecision) { this.dateDecision = dateDecision; }
}
