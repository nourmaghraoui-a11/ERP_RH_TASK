package com.erp.rh.paie;

import com.erp.rh.commun.employe.Employe;
import com.erp.rh.commun.employe.EmployeService;
import com.erp.rh.commun.employe.StatutEmploye;
import com.erp.rh.commun.exception.BusinessException;
import com.erp.rh.commun.exception.ConflictException;
import com.erp.rh.commun.exception.ResourceNotFoundException;
import com.erp.rh.conges.DemandeConge;
import com.erp.rh.conges.DemandeCongeRepository;
import com.erp.rh.conges.StatutConge;
import com.erp.rh.conges.TypeConge;
import com.erp.rh.frais.FraisService;
import com.erp.rh.paie.CalculPaieService.EntreesPaie;
import com.erp.rh.paie.CalculPaieService.ResultatPaie;
import com.erp.rh.simulation.BanqueSimulee;
import com.erp.rh.simulation.ComptabiliteSimulee;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class PaieService {

    private static final int JOURS_MAX_ABSENCE = 30;

    private final ProfilSalarialRepository profilRepo;
    private final BulletinPaieRepository bulletinRepo;
    private final EmployeService employeService;
    private final CalculPaieService calcul;
    private final FraisService fraisService;
    private final DemandeCongeRepository congeRepo;
    private final ComptabiliteSimulee comptabilite;
    private final BanqueSimulee banque;

    public PaieService(ProfilSalarialRepository profilRepo,
                       BulletinPaieRepository bulletinRepo,
                       EmployeService employeService,
                       CalculPaieService calcul,
                       FraisService fraisService,
                       DemandeCongeRepository congeRepo,
                       ComptabiliteSimulee comptabilite,
                       BanqueSimulee banque) {
        this.profilRepo = profilRepo;
        this.bulletinRepo = bulletinRepo;
        this.employeService = employeService;
        this.calcul = calcul;
        this.fraisService = fraisService;
        this.congeRepo = congeRepo;
        this.comptabilite = comptabilite;
        this.banque = banque;
    }

    // ------------------------------------------------------------------ Profil salarial

    /** Crée ou met à jour le profil salarial d'un employé. */
    public ProfilSalarial definirProfil(ProfilSalarialRequest req) {
        employeService.trouver(req.employeId());
        ProfilSalarial profil = profilRepo.findByEmployeId(req.employeId()).orElseGet(ProfilSalarial::new);
        profil.setEmployeId(req.employeId());
        profil.setSalaireBrutBase(req.salaireBrutBase());
        profil.setPrimesFixes(req.primesFixes() == null ? BigDecimal.ZERO : req.primesFixes());
        profil.setChefDeFamille(Boolean.TRUE.equals(req.chefDeFamille()));
        profil.setNombreEnfants(req.nombreEnfants() == null ? 0 : req.nombreEnfants());
        return profilRepo.save(profil);
    }

    @Transactional(readOnly = true)
    public ProfilSalarial trouverProfil(Long employeId) {
        return profilRepo.findByEmployeId(employeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Aucun profil salarial pour l'employé " + employeId));
    }

    // ------------------------------------------------------------------ Génération

    public BulletinPaie genererBulletin(GenererBulletinRequest req) {
        Employe employe = employeService.trouver(req.employeId());
        YearMonth periode = YearMonth.of(req.annee(), req.mois());
        verifierEligibilite(employe, periode);
        ProfilSalarial profil = trouverProfil(req.employeId());
        if (bulletinRepo.existsByEmployeIdAndAnneeAndMois(req.employeId(), req.annee(), req.mois())) {
            throw new ConflictException("Un bulletin existe déjà pour l'employé " + req.employeId()
                    + " en " + periode + ".");
        }
        return creerBulletin(profil, periode, req.primeExceptionnelle());
    }

    /** Génère les bulletins de tous les employés actifs (ou en intégration) qui ont un profil salarial. */
    public LotPaieResponse genererLot(LotPaieRequest req) {
        YearMonth periode = YearMonth.of(req.annee(), req.mois());
        verifierPasFutur(periode);
        List<Employe> employes = new ArrayList<>(employeService.lister(null, StatutEmploye.ACTIF));
        employes.addAll(employeService.lister(null, StatutEmploye.EN_INTEGRATION));

        int generes = 0;
        List<String> ignores = new ArrayList<>();
        for (Employe e : employes) {
            String matricule = e.getMatricule();
            if (e.getDateEmbauche().isAfter(periode.atEndOfMonth())) {
                ignores.add(matricule + " : pas encore embauché en " + periode);
                continue;
            }
            ProfilSalarial profil = profilRepo.findByEmployeId(e.getId()).orElse(null);
            if (profil == null) {
                ignores.add(matricule + " : aucun profil salarial");
                continue;
            }
            if (bulletinRepo.existsByEmployeIdAndAnneeAndMois(e.getId(), req.annee(), req.mois())) {
                ignores.add(matricule + " : bulletin déjà généré");
                continue;
            }
            creerBulletin(profil, periode, null);
            generes++;
        }
        return new LotPaieResponse(req.annee(), req.mois(), generes, ignores);
    }

    // ------------------------------------------------------------------ Cycle de vie du bulletin

    /** BROUILLON -> A_CORRIGER : la comptabilité renvoie le bulletin aux RH avec un motif obligatoire. */
    public BulletinPaie renvoyerACorriger(Long id, String commentaire, Long decideurId) {
        if (commentaire == null || commentaire.isBlank()) {
            throw new BusinessException("Un commentaire est obligatoire pour renvoyer un bulletin à corriger.");
        }
        BulletinPaie b = trouver(id);
        if (b.getStatut() != StatutBulletin.BROUILLON) {
            throw new BusinessException("Seul un bulletin BROUILLON peut être renvoyé à corriger.");
        }
        b.setStatut(StatutBulletin.A_CORRIGER);
        b.setCommentaireCorrection(commentaire.trim());
        b.setDecideParId(decideurId);
        b.setDateDecision(LocalDate.now());
        return b;
    }

    /** A_CORRIGER -> BROUILLON : les RH recalculent et régénèrent le bulletin corrigé. */
    public BulletinPaie corrigerEtRegenerer(Long id, BigDecimal primeExceptionnelle) {
        BulletinPaie b = trouver(id);
        if (b.getStatut() != StatutBulletin.A_CORRIGER) {
            throw new BusinessException("Seul un bulletin A_CORRIGER peut être corrigé et régénéré.");
        }
        ProfilSalarial profil = trouverProfil(b.getEmployeId());
        YearMonth periode = YearMonth.of(b.getAnnee(), b.getMois());

        fraisService.libererDeLaPaie(b.getId());
        appliquerCalcul(b, profil, periode, primeExceptionnelle);
        b.setStatut(StatutBulletin.BROUILLON);
        b.setDateGeneration(LocalDate.now());
        fraisService.reserverPourPaie(b.getEmployeId(), b.getId());
        return b;
    }

    /** BROUILLON -> VALIDE : envoie l'écriture à la comptabilité (simulée). */
    public BulletinPaie valider(Long id) {
        BulletinPaie b = trouver(id);
        if (b.getStatut() != StatutBulletin.BROUILLON) {
            throw new BusinessException("Seul un bulletin BROUILLON peut être validé.");
        }
        String periode = String.format("%04d-%02d", b.getAnnee(), b.getMois());
        String reference = comptabilite.comptabiliserPaie(b.getId(), b.getEmployeId(), periode,
                b.getSalaireBrut(), b.getChargesPatronales(), b.getNetAPayer());
        b.setReferenceComptable(reference);
        b.setStatut(StatutBulletin.VALIDE);
        return b;
    }

    /** VALIDE -> PAYE : ordre de virement à la banque (simulée) et remboursement des notes de frais liées. */
    public BulletinPaie payer(Long id) {
        BulletinPaie b = trouver(id);
        if (b.getStatut() != StatutBulletin.VALIDE) {
            throw new BusinessException("Seul un bulletin VALIDE peut être payé.");
        }
        Employe employe = employeService.trouver(b.getEmployeId());
        String motif = String.format("Salaire %02d/%04d", b.getMois(), b.getAnnee());
        String reference = banque.ordreVirement(b.getEmployeId(),
                employe.getPrenom() + " " + employe.getNom(), b.getNetAPayer(), motif);
        b.setReferenceVirement(reference);
        b.setDatePaiement(LocalDate.now());
        b.setStatut(StatutBulletin.PAYE);
        fraisService.marquerRemboursees(b.getId());
        return b;
    }

    /** Supprime un bulletin BROUILLON ou A_CORRIGER et libère les notes de frais qu'il réservait. */
    public void supprimer(Long id) {
        BulletinPaie b = trouver(id);
        if (b.getStatut() != StatutBulletin.BROUILLON && b.getStatut() != StatutBulletin.A_CORRIGER) {
            throw new BusinessException("Un bulletin VALIDE ou PAYE ne peut plus être supprimé.");
        }
        fraisService.libererDeLaPaie(id);
        bulletinRepo.delete(b);
    }

    // ------------------------------------------------------------------ Consultation

    @Transactional(readOnly = true)
    public BulletinPaie trouver(Long id) {
        return bulletinRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bulletin de paie introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public List<BulletinPaie> lister(Long employeId, Integer annee, Integer mois, StatutBulletin statut) {
        List<BulletinPaie> bulletins;
        if (employeId != null) {
            bulletins = bulletinRepo.findByEmployeIdOrderByAnneeDescMoisDesc(employeId);
        } else if (annee != null && mois != null) {
            bulletins = bulletinRepo.findByAnneeAndMoisOrderByEmployeId(annee, mois);
        } else {
            bulletins = bulletinRepo.findAllByOrderByAnneeDescMoisDescEmployeIdAsc();
        }
        return bulletins.stream()
                .filter(b -> annee == null || b.getAnnee() == annee)
                .filter(b -> mois == null || b.getMois() == mois)
                .filter(b -> statut == null || b.getStatut() == statut)
                .toList();
    }

    @Transactional(readOnly = true)
    public SynthesePaieResponse synthese(int annee, int mois) {
        List<BulletinPaie> bulletins = bulletinRepo.findByAnneeAndMoisOrderByEmployeId(annee, mois);
        return new SynthesePaieResponse(annee, mois, bulletins.size(),
                somme(bulletins, BulletinPaie::getSalaireBrut),
                somme(bulletins, BulletinPaie::getCnssSalarie),
                somme(bulletins, BulletinPaie::getIrpp),
                somme(bulletins, BulletinPaie::getCss),
                somme(bulletins, BulletinPaie::getRemboursementFrais),
                somme(bulletins, BulletinPaie::getNetAPayer),
                somme(bulletins, BulletinPaie::getChargesPatronales),
                somme(bulletins, BulletinPaie::getCoutEmployeur));
    }

    // ------------------------------------------------------------------ Interne

    private BulletinPaie creerBulletin(ProfilSalarial profil, YearMonth periode, BigDecimal primeExceptionnelle) {
        Long employeId = profil.getEmployeId();
        BulletinPaie b = new BulletinPaie();
        b.setEmployeId(employeId);
        b.setAnnee(periode.getYear());
        b.setMois(periode.getMonthValue());
        appliquerCalcul(b, profil, periode, primeExceptionnelle);
        BulletinPaie saved = bulletinRepo.save(b);

        fraisService.reserverPourPaie(employeId, saved.getId());
        return saved;
    }

    private void appliquerCalcul(BulletinPaie b, ProfilSalarial profil, YearMonth periode, BigDecimal primeExceptionnelle) {
        Long employeId = profil.getEmployeId();
        int joursAbsence = joursSansSolde(employeId, periode);
        BigDecimal frais = fraisService.montantARembourser(employeId);
        BigDecimal prime = primeExceptionnelle == null ? BigDecimal.ZERO.setScale(3) : primeExceptionnelle;

        ResultatPaie r = calcul.calculer(new EntreesPaie(
                profil.getSalaireBrutBase(), profil.getPrimesFixes(), prime, joursAbsence,
                profil.isChefDeFamille(), profil.getNombreEnfants(), frais));

        b.setSalaireBase(profil.getSalaireBrutBase());
        b.setPrimesFixes(profil.getPrimesFixes());
        b.setPrimeExceptionnelle(prime);
        b.setJoursAbsenceNonPayee(joursAbsence);
        b.setRetenueAbsence(r.retenueAbsence());
        b.setSalaireBrut(r.salaireBrut());
        b.setCnssSalarie(r.cnssSalarie());
        b.setIrpp(r.irpp());
        b.setCss(r.css());
        b.setRemboursementFrais(frais);
        b.setNetAPayer(r.netAPayer());
        b.setChargesPatronales(r.chargesPatronales());
        b.setCoutEmployeur(r.coutEmployeur());
    }

    private void verifierEligibilite(Employe employe, YearMonth periode) {
        verifierPasFutur(periode);
        if (employe.getStatut() == StatutEmploye.INACTIF) {
            throw new BusinessException("L'employé " + employe.getMatricule() + " est INACTIF : pas de paie.");
        }
        if (employe.getDateEmbauche().isAfter(periode.atEndOfMonth())) {
            throw new BusinessException("L'employé " + employe.getMatricule()
                    + " n'est pas encore embauché en " + periode + ".");
        }
    }

    private void verifierPasFutur(YearMonth periode) {
        if (periode.isAfter(YearMonth.now())) {
            throw new BusinessException("Impossible de générer la paie d'un mois futur (" + periode + ").");
        }
    }

    /** Jours calendaires de congé SANS_SOLDE approuvé qui tombent dans le mois (plafonnés à 30). */
    int joursSansSolde(Long employeId, YearMonth periode) {
        LocalDate debutMois = periode.atDay(1);
        LocalDate finMois = periode.atEndOfMonth();
        long total = congeRepo.findByEmployeIdAndStatut(employeId, StatutConge.APPROUVE).stream()
                .filter(d -> d.getTypeConge() == TypeConge.SANS_SOLDE)
                .mapToLong(d -> joursDansPeriode(d, debutMois, finMois))
                .sum();
        return (int) Math.min(total, JOURS_MAX_ABSENCE);
    }

    private static long joursDansPeriode(DemandeConge d, LocalDate debutMois, LocalDate finMois) {
        LocalDate debut = d.getDateDebut().isAfter(debutMois) ? d.getDateDebut() : debutMois;
        LocalDate fin = d.getDateFin().isBefore(finMois) ? d.getDateFin() : finMois;
        return fin.isBefore(debut) ? 0 : ChronoUnit.DAYS.between(debut, fin) + 1;
    }

    private static BigDecimal somme(List<BulletinPaie> bulletins,
                                    java.util.function.Function<BulletinPaie, BigDecimal> champ) {
        return bulletins.stream().map(champ).reduce(BigDecimal.ZERO, BigDecimal::add).setScale(3);
    }
}
