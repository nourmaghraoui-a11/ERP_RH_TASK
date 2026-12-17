package com.erp.rh.formation;

import com.erp.rh.commun.employe.EmployeService;
import com.erp.rh.simulation.ComptabiliteSimulee;
import com.erp.rh.simulation.ComptabiliteSimulee.ResultatBudgetFormation;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class FormationService {

    private static final Set<StatutInscription> STATUTS_DOUBLON = Set.of(
            StatutInscription.DEMANDEE,
            StatutInscription.VALIDEE_MANAGER,
            StatutInscription.INSCRIT,
            StatutInscription.TERMINE
    );

    private static final Set<StatutInscription> STATUTS_PLACES_OCCUPEES = Set.of(
            StatutInscription.INSCRIT,
            StatutInscription.TERMINE
    );

    private final FormationRepository formationRepo;
    private final InscriptionFormationRepository inscriptionRepo;
    private final EmployeService employeService;
    private final ComptabiliteSimulee comptabilite;

    public FormationService(FormationRepository formationRepo,
                            InscriptionFormationRepository inscriptionRepo,
                            EmployeService employeService,
                            ComptabiliteSimulee comptabilite) {
        this.formationRepo = formationRepo;
        this.inscriptionRepo = inscriptionRepo;
        this.employeService = employeService;
        this.comptabilite = comptabilite;
    }

    public Formation creer(FormationRequest req) {
        verifierDates(req);
        Formation f = new Formation();
        appliquer(f, req);
        return formationRepo.save(f);
    }

    @Transactional(readOnly = true)
    public List<Formation> lister() {
        return formationRepo.findByActifTrue();
    }

    @Transactional(readOnly = true)
    public Formation trouver(Long id) {
        return formationRepo.findById(id)
                .orElseThrow(() -> new FormationIntrouvableException("Formation introuvable : " + id));
    }

    public Formation modifier(Long id, FormationRequest req) {
        verifierDates(req);
        Formation f = trouver(id);
        long inscrits = inscriptionRepo.countByFormationIdAndStatutIn(id, STATUTS_PLACES_OCCUPEES);
        if (req.placesMax() < inscrits) {
            throw new FormationException(
                    "Le nombre de places ne peut pas être inférieur au nombre d'inscrits (" + inscrits + ").");
        }
        appliquer(f, req);
        return f;
    }

    /**
     * Supprime physiquement la formation uniquement si elle n'a aucun historique d'inscriptions ;
     * sinon la désactive logiquement afin de préserver l'historique et les engagements budgétaires.
     */
    public void supprimer(Long id) {
        Formation f = trouver(id);
        if (inscriptionRepo.existsByFormationId(id)) {
            f.setActif(false);
            return;
        }
        formationRepo.delete(f);
    }

    public InscriptionFormation demander(Long formationId, Long employeId, String motif) {
        Formation f = trouver(formationId);
        if (!f.isActif()) {
            throw new FormationException("Cette formation n'est plus active.");
        }
        employeService.trouver(employeId);
        if (inscriptionRepo.existsByFormationIdAndEmployeIdAndStatutIn(formationId, employeId, STATUTS_DOUBLON)) {
            throw new FormationException("Une demande ou inscription active existe déjà pour cet employé sur cette formation.");
        }
        InscriptionFormation i = new InscriptionFormation();
        i.setFormationId(formationId);
        i.setEmployeId(employeId);
        i.setStatut(StatutInscription.DEMANDEE);
        i.setMotifDemande(motif == null || motif.isBlank() ? null : motif.trim());
        return inscriptionRepo.save(i);
    }

    public InscriptionFormation validerParManager(Long inscriptionId, Long managerId, String commentaire) {
        InscriptionFormation i = trouverInscription(inscriptionId);
        if (i.getStatut() != StatutInscription.DEMANDEE) {
            throw new FormationException("Seule une demande au statut DEMANDEE peut être validée par le manager.");
        }
        if (managerId != null && managerId.equals(i.getEmployeId())) {
            throw new FormationException("Un employé ne peut pas valider sa propre demande de formation.");
        }
        i.setStatut(StatutInscription.VALIDEE_MANAGER);
        i.setCommentaireDecision(commentaire == null || commentaire.isBlank() ? null : commentaire.trim());
        i.setDecideParId(managerId);
        i.setDateDecision(LocalDate.now());
        return i;
    }

    public InscriptionFormation refuser(Long inscriptionId, Long decideurId, String commentaire) {
        if (commentaire == null || commentaire.isBlank()) {
            throw new FormationException("Un motif est obligatoire pour refuser une demande de formation.");
        }
        InscriptionFormation i = trouverInscription(inscriptionId);
        if (i.getStatut() != StatutInscription.DEMANDEE && i.getStatut() != StatutInscription.VALIDEE_MANAGER) {
            throw new FormationException("Seule une demande DEMANDEE ou VALIDEE_MANAGER peut être refusée.");
        }
        if (decideurId != null && decideurId.equals(i.getEmployeId())) {
            throw new FormationException("Un employé ne peut pas traiter sa propre demande de formation.");
        }
        i.setStatut(StatutInscription.REFUSEE);
        i.setCommentaireDecision(commentaire.trim());
        i.setDecideParId(decideurId);
        i.setDateDecision(LocalDate.now());
        return i;
    }

    /**
     * Inscription définitive par les RH après validation manager :
     * 1. Verrouillage pessimiste de la formation contre les inscriptions simultanées.
     * 2. Contrôle des places disponibles.
     * 3. Contrôle et engagement du budget auprès de la comptabilité simulée (année = année de début de la formation).
     */
    public InscriptionFormation inscrireApresBudget(Long inscriptionId, Long rhId) {
        InscriptionFormation i = trouverInscription(inscriptionId);
        if (i.getStatut() != StatutInscription.VALIDEE_MANAGER) {
            throw new FormationException(
                    "L'inscription définitive nécessite une validation préalable du manager (statut actuel : "
                            + i.getStatut() + ").");
        }

        Formation f = formationRepo.findByIdForUpdate(i.getFormationId())
                .orElseThrow(() -> new FormationIntrouvableException("Formation introuvable : " + i.getFormationId()));
        if (!f.isActif()) {
            throw new FormationException("Impossible d'inscrire : la formation n'est plus active.");
        }

        long inscrits = inscriptionRepo.countByFormationIdAndStatutIn(f.getId(), STATUTS_PLACES_OCCUPEES);
        if (inscrits >= f.getPlacesMax()) {
            throw new FormationException("Il n'y a plus de places disponibles.");
        }

        int anneeBudgetaire = f.getDateDebut().getYear();
        ResultatBudgetFormation resultat = comptabilite.verifierEtEngagerBudgetFormation(
                i.getId(), f.getId(), i.getEmployeId(), anneeBudgetaire, f.getCout());

        i.setDecideParId(rhId);
        i.setDateDecision(LocalDate.now());
        if (!resultat.disponible()) {
            i.setStatut(StatutInscription.REFUSEE);
            i.setCommentaireDecision(resultat.motif());
            return i;
        }

        i.setStatut(StatutInscription.INSCRIT);
        i.setReferenceBudget(resultat.referenceBudget());
        return i;
    }

    @Transactional(readOnly = true)
    public List<InscriptionFormation> inscriptionsDeFormation(Long formationId) {
        trouver(formationId);
        return inscriptionRepo.findByFormationId(formationId);
    }

    @Transactional(readOnly = true)
    public List<InscriptionFormation> inscriptionsDeEmploye(Long employeId) {
        return inscriptionRepo.findByEmployeId(employeId);
    }

    @Transactional(readOnly = true)
    public InscriptionFormation trouverInscription(Long id) {
        return inscriptionRepo.findById(id)
                .orElseThrow(() -> new FormationIntrouvableException("Inscription introuvable : " + id));
    }

    public InscriptionFormation terminer(Long inscriptionId) {
        InscriptionFormation i = trouverInscription(inscriptionId);
        if (i.getStatut() != StatutInscription.INSCRIT) {
            throw new FormationException("Seule une inscription INSCRIT peut être terminée.");
        }
        i.setStatut(StatutInscription.TERMINE);
        return i;
    }

    public InscriptionFormation annuler(Long inscriptionId) {
        InscriptionFormation i = trouverInscription(inscriptionId);
        if (i.getStatut() != StatutInscription.DEMANDEE
                && i.getStatut() != StatutInscription.VALIDEE_MANAGER
                && i.getStatut() != StatutInscription.INSCRIT) {
            throw new FormationException("Cette demande ou inscription ne peut plus être annulée (statut : "
                    + i.getStatut() + ").");
        }
        if (i.getStatut() == StatutInscription.INSCRIT) {
            comptabilite.libererBudgetFormation(i.getId());
        }
        i.setStatut(StatutInscription.ANNULE);
        return i;
    }

    private void verifierDates(FormationRequest req) {
        if (req.dateFin().isBefore(req.dateDebut())) {
            throw new FormationException("La date de fin doit être après la date de début.");
        }
    }

    private void appliquer(Formation f, FormationRequest r) {
        f.setTitre(r.titre().trim());
        f.setDescription(r.description());
        f.setDateDebut(r.dateDebut());
        f.setDateFin(r.dateFin());
        f.setDureeHeures(r.dureeHeures());
        f.setPlacesMax(r.placesMax());
        BigDecimal cout = r.cout() == null ? BigDecimal.ZERO : r.cout();
        f.setCout(cout.setScale(3, RoundingMode.HALF_UP));
    }
}
