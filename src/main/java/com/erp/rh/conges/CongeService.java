package com.erp.rh.conges;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.time.temporal.ChronoUnit;
@Service
@Transactional
public class CongeService {

    private final DemandeCongeRepository repository;

    public CongeService(DemandeCongeRepository repository) {
        this.repository = repository;
    }

    public DemandeConge demander(DemandeCongeRequest req) {
        if (req.dateFin().isBefore(req.dateDebut())) {
            throw new CongeException("La date de fin doit être après la date de début.");
        }

        List<DemandeConge> chevauchements = repository
                .findByEmployeIdAndStatutAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
                        req.employeId(), StatutConge.APPROUVE, req.dateFin(), req.dateDebut());
        if (!chevauchements.isEmpty()) {
            throw new CongeException("Un congé approuvé existe déjà sur cette période.");
        }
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
        DemandeConge demande = trouver(id);
        if (demande.getStatut() == StatutConge.REFUSE || demande.getStatut() == StatutConge.ANNULE) {
            throw new CongeException("Cette demande ne peut plus être annulée.");
        }
        demande.setStatut(StatutConge.ANNULE);
        return demande;
    }

    private DemandeConge decider(Long id, StatutConge nouveauStatut, String commentaire) {
        DemandeConge demande = trouver(id);
        if (demande.getStatut() != StatutConge.EN_ATTENTE) {
            throw new CongeException("Seule une demande EN_ATTENTE peut être traitée.");
        }
        if (nouveauStatut == StatutConge.APPROUVE) {
            verifierSoldeSuffisant(demande.getEmployeId(), demande.getTypeConge(),
                    demande.getDateDebut(), demande.getDateFin());
        }
        demande.setStatut(nouveauStatut);
        demande.setCommentaireManager(commentaire);
        return demande;
    }
    private static final int JOURS_ANNUELS = 25;

    @Transactional(readOnly = true)
    public SoldeCongeResponse solde(Long employeId, int annee) {
        long pris = repository.findByEmployeId(employeId).stream()
                .filter(d -> d.getStatut() == StatutConge.APPROUVE)
                .filter(d -> d.getTypeConge() == TypeConge.ANNUEL)
                .filter(d -> d.getDateDebut().getYear() == annee)
                .mapToLong(d -> ChronoUnit.DAYS.between(d.getDateDebut(), d.getDateFin()) + 1)
                .sum();
        return new SoldeCongeResponse(employeId, annee, JOURS_ANNUELS, pris, JOURS_ANNUELS - pris);
    }

    private void verifierSoldeSuffisant(Long employeId, TypeConge typeConge,
                                        java.time.LocalDate dateDebut, java.time.LocalDate dateFin) {
        if (typeConge != TypeConge.ANNUEL) {
            return;
        }
        long joursDemandes = ChronoUnit.DAYS.between(dateDebut, dateFin) + 1;
        SoldeCongeResponse soldeActuel = solde(employeId, dateDebut.getYear());
        if (joursDemandes > soldeActuel.joursRestants()) {
            throw new CongeException("Solde de congés insuffisant : " + soldeActuel.joursRestants()
                    + " jour(s) restant(s) pour " + joursDemandes + " jour(s) demandé(s).");
        }
    }
}