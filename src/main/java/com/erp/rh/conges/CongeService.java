package com.erp.rh.conges;

import com.erp.rh.commun.employe.EmployeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Transactional
public class CongeService {

    private static final int JOURS_ANNUELS = 25;

    private final DemandeCongeRepository repository;
    private final EmployeService employeService;

    public CongeService(DemandeCongeRepository repository, EmployeService employeService) {
        this.repository = repository;
        this.employeService = employeService;
    }

    public DemandeConge demander(DemandeCongeRequest req) {
        employeService.trouver(req.employeId());
        if (req.dateFin().isBefore(req.dateDebut())) {
            throw new CongeException("La date de fin doit être après la date de début.");
        }

        verifierAbsenceChevauchement(req.employeId(), req.dateDebut(), req.dateFin(), null);
        verifierSoldeSuffisant(req.employeId(), req.typeConge(), req.dateDebut(), req.dateFin());

        DemandeConge demande = new DemandeConge();
        demande.setEmployeId(req.employeId());
        demande.setTypeConge(req.typeConge());
        demande.setDateDebut(req.dateDebut());
        demande.setDateFin(req.dateFin());
        demande.setMotif(req.motif());
        return repository.save(demande);
    }

    @Transactional(readOnly = true)
    public List<DemandeConge> lister(Long employeId, StatutConge statut) {
        if (employeId != null && statut != null) {
            return repository.findByEmployeIdAndStatut(employeId, statut);
        }
        if (employeId != null) {
            return repository.findByEmployeId(employeId);
        }
        if (statut != null) {
            return repository.findByStatut(statut);
        }
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public DemandeConge trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new CongeIntrouvableException("Demande de congé introuvable : " + id));
    }

    public DemandeConge approuver(Long id, String commentaire) {
        return decider(id, StatutConge.APPROUVE, commentaire);
    }

    public DemandeConge refuser(Long id, String commentaire) {
        return decider(id, StatutConge.REFUSE, commentaire);
    }

    public DemandeConge annuler(Long id) {
        DemandeConge demande = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new CongeIntrouvableException("Demande de congé introuvable : " + id));
        if (demande.getStatut() == StatutConge.REFUSE || demande.getStatut() == StatutConge.ANNULE) {
            throw new CongeException("Cette demande ne peut plus être annulée.");
        }
        demande.setStatut(StatutConge.ANNULE);
        return demande;
    }

    private DemandeConge decider(Long id, StatutConge nouveauStatut, String commentaire) {
        DemandeConge demande = repository.findByIdForUpdate(id)
                .orElseThrow(() -> new CongeIntrouvableException("Demande de congé introuvable : " + id));
        if (demande.getStatut() != StatutConge.EN_ATTENTE) {
            throw new CongeException("Seule une demande EN_ATTENTE peut être traitée.");
        }
        if (nouveauStatut == StatutConge.APPROUVE) {
            verifierAbsenceChevauchement(demande.getEmployeId(),
                    demande.getDateDebut(), demande.getDateFin(), demande.getId());
            verifierSoldeSuffisant(demande.getEmployeId(), demande.getTypeConge(),
                    demande.getDateDebut(), demande.getDateFin());
        }
        demande.setStatut(nouveauStatut);
        demande.setCommentaireManager(commentaire);
        return demande;
    }

    @Transactional(readOnly = true)
    public SoldeCongeResponse solde(Long employeId, int annee) {
        employeService.trouver(employeId);
        return calculerSolde(employeId, annee);
    }

    private SoldeCongeResponse calculerSolde(Long employeId, int annee) {
        long pris = repository.findByEmployeId(employeId).stream()
                .filter(d -> d.getStatut() == StatutConge.APPROUVE)
                .filter(d -> d.getTypeConge() == TypeConge.ANNUEL)
                .mapToLong(d -> joursDansAnnee(d.getDateDebut(), d.getDateFin(), annee))
                .sum();
        return new SoldeCongeResponse(employeId, annee, JOURS_ANNUELS, pris, JOURS_ANNUELS - pris);
    }

    private void verifierAbsenceChevauchement(Long employeId, LocalDate debut, LocalDate fin, Long demandeExclueId) {
        List<DemandeConge> chevauchements = repository
                .findByEmployeIdAndStatutAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
                        employeId, StatutConge.APPROUVE, fin, debut)
                .stream()
                .filter(d -> demandeExclueId == null || !demandeExclueId.equals(d.getId()))
                .toList();
        if (!chevauchements.isEmpty()) {
            throw new CongeException("Un congé approuvé existe déjà sur cette période.");
        }
    }

    private void verifierSoldeSuffisant(Long employeId, TypeConge typeConge,
                                        LocalDate dateDebut, LocalDate dateFin) {
        if (typeConge != TypeConge.ANNUEL) {
            return;
        }
        for (int annee = dateDebut.getYear(); annee <= dateFin.getYear(); annee++) {
            long joursAnnee = joursDansAnnee(dateDebut, dateFin, annee);
            if (joursAnnee <= 0) {
                continue;
            }
            SoldeCongeResponse soldeAnnee = calculerSolde(employeId, annee);
            if (joursAnnee > soldeAnnee.joursRestants()) {
                throw new CongeException("Solde de congés insuffisant pour " + annee + " : "
                        + soldeAnnee.joursRestants() + " jour(s) restant(s) pour "
                        + joursAnnee + " jour(s) demandé(s).");
            }
        }
    }

    private static long joursDansAnnee(LocalDate dateDebut, LocalDate dateFin, int annee) {
        LocalDate debutAnnee = LocalDate.of(annee, 1, 1);
        LocalDate finAnnee = LocalDate.of(annee, 12, 31);
        LocalDate debut = dateDebut.isAfter(debutAnnee) ? dateDebut : debutAnnee;
        LocalDate fin = dateFin.isBefore(finAnnee) ? dateFin : finAnnee;
        return fin.isBefore(debut) ? 0 : ChronoUnit.DAYS.between(debut, fin) + 1;
    }
}
