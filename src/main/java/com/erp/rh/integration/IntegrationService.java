package com.erp.rh.integration;

import com.erp.rh.commun.employe.EmployeService;
import com.erp.rh.commun.employe.StatutEmploye;
import com.erp.rh.commun.exception.BusinessException;
import com.erp.rh.commun.exception.ConflictException;
import com.erp.rh.commun.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class IntegrationService {

    private final ParcoursIntegrationRepository parcoursRepo;
    private final TacheIntegrationRepository tacheRepo;
    private final EmployeService employeService;

    public IntegrationService(ParcoursIntegrationRepository parcoursRepo,
                              TacheIntegrationRepository tacheRepo,
                              EmployeService employeService) {
        this.parcoursRepo = parcoursRepo;
        this.tacheRepo = tacheRepo;
        this.employeService = employeService;
    }

    public ParcoursIntegration demarrer(ParcoursIntegrationRequest req) {
        if (req.dateFinPrevue().isBefore(req.dateDebut())) {
            throw new BusinessException("La date de fin prévue doit être après la date de début.");
        }
        employeService.trouver(req.employeId());
        if (req.tuteurId() != null) {
            if (req.tuteurId().equals(req.employeId())) {
                throw new BusinessException("Un employé ne peut pas être son propre tuteur.");
            }
            employeService.trouver(req.tuteurId());
        }
        if (parcoursRepo.existsByEmployeId(req.employeId())) {
            throw new ConflictException("Un parcours d'intégration existe déjà pour l'employé " + req.employeId());
        }

        employeService.changerStatut(req.employeId(), StatutEmploye.EN_INTEGRATION);

        ParcoursIntegration parcours = new ParcoursIntegration();
        parcours.setEmployeId(req.employeId());
        parcours.setTuteurId(req.tuteurId());
        parcours.setDateDebut(req.dateDebut());
        parcours.setDateFinPrevue(req.dateFinPrevue());
        parcours.setCommentaire(req.commentaire());
        ParcoursIntegration saved = parcoursRepo.save(parcours);

        if (!Boolean.FALSE.equals(req.genererTachesParDefaut())) {
            genererTachesStandard(saved);
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public List<ParcoursIntegration> listerParcours(StatutIntegration statut) {
        if (statut != null) {
            return parcoursRepo.findByStatut(statut);
        }
        return parcoursRepo.findAll();
    }

    @Transactional(readOnly = true)
    public ParcoursIntegration trouver(Long id) {
        return parcoursRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Parcours d'intégration introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public ParcoursIntegration trouverParEmploye(Long employeId) {
        return parcoursRepo.findByEmployeId(employeId)
                .orElseThrow(() -> new ResourceNotFoundException("Aucun parcours d'intégration pour l'employé " + employeId));
    }

    public TacheIntegration ajouterTache(Long parcoursId, TacheIntegrationRequest req) {
        ParcoursIntegration parcours = trouver(parcoursId);
        if (parcours.getStatut() != StatutIntegration.EN_COURS) {
            throw new BusinessException("Impossible d'ajouter une tâche à un parcours non EN_COURS.");
        }
        if (req.responsableId() != null) {
            employeService.trouver(req.responsableId());
        }
        TacheIntegration tache = new TacheIntegration();
        tache.setParcoursId(parcoursId);
        tache.setTitre(req.titre().trim());
        tache.setDescription(req.description());
        tache.setCategorie(req.categorie());
        tache.setResponsableId(req.responsableId());
        tache.setDateEcheance(req.dateEcheance());
        tache.setObligatoire(req.obligatoire() == null || req.obligatoire());
        return tacheRepo.save(tache);
    }

    @Transactional(readOnly = true)
    public List<TacheIntegration> listerTaches(Long parcoursId) {
        trouver(parcoursId);
        return tacheRepo.findByParcoursIdOrderByDateEcheanceAscIdAsc(parcoursId);
    }

    public TacheIntegration changerStatutTache(Long parcoursId, Long tacheId, StatutTache statut) {
        if (statut == null) {
            throw new BusinessException("Le statut de la tâche est obligatoire.");
        }
        ParcoursIntegration parcours = trouver(parcoursId);
        if (parcours.getStatut() != StatutIntegration.EN_COURS) {
            throw new BusinessException("Impossible de modifier les tâches d'un parcours qui n'est plus EN_COURS.");
        }
        TacheIntegration tache = tacheRepo.findById(tacheId)
                .orElseThrow(() -> new ResourceNotFoundException("Tâche introuvable : " + tacheId));
        if (!tache.getParcoursId().equals(parcoursId)) {
            throw new BusinessException("Cette tâche n'appartient pas au parcours " + parcoursId);
        }
        tache.setStatut(statut);
        tache.setDateCompletion(statut == StatutTache.TERMINEE ? LocalDate.now() : null);
        return tache;
    }

    @Transactional(readOnly = true)
    public ProgressionIntegrationResponse calculerProgression(Long parcoursId) {
        ParcoursIntegration parcours = trouver(parcoursId);
        List<TacheIntegration> taches = tacheRepo.findByParcoursIdOrderByDateEcheanceAscIdAsc(parcoursId);
        long total = taches.size();
        long terminees = taches.stream().filter(t -> t.getStatut() == StatutTache.TERMINEE).count();
        long obligatoiresRestantes = taches.stream()
                .filter(t -> t.isObligatoire() && t.getStatut() != StatutTache.TERMINEE)
                .count();
        int pourcentage = total == 0 ? 100 : (int) Math.round((terminees * 100.0) / total);
        return new ProgressionIntegrationResponse(
                parcours.getId(),
                parcours.getEmployeId(),
                parcours.getStatut(),
                total,
                terminees,
                obligatoiresRestantes,
                pourcentage
        );
    }

    public ParcoursIntegration evaluerPeriodeEssai(Long parcoursId,
                                                     EvaluationPeriodeEssaiRequest req,
                                                     Long evaluateurId) {
        ParcoursIntegration parcours = trouver(parcoursId);
        if (parcours.getStatut() != StatutIntegration.EN_COURS) {
            throw new BusinessException("Seul un parcours EN_COURS peut faire l'objet d'une évaluation de période d'essai.");
        }
        if (evaluateurId != null && evaluateurId.equals(parcours.getEmployeId())) {
            throw new BusinessException("Un employé ne peut pas évaluer sa propre période d'essai.");
        }

        if (req.decision() == DecisionPeriodeEssai.VALIDEE) {
            long restantes = tacheRepo.countByParcoursIdAndObligatoireTrueAndStatutNot(parcoursId, StatutTache.TERMINEE);
            if (restantes > 0) {
                throw new BusinessException("Impossible de valider la période d'essai : il reste "
                        + restantes + " tâche(s) obligatoire(s) non terminée(s).");
            }
            parcours.setStatut(StatutIntegration.TERMINE);
            employeService.changerStatut(parcours.getEmployeId(), StatutEmploye.ACTIF);
        } else {
            if (req.commentaire() == null || req.commentaire().isBlank()) {
                throw new BusinessException("Un commentaire est obligatoire en cas de non-validation de la période d'essai.");
            }
            parcours.setStatut(StatutIntegration.NON_CONFIRME);
            employeService.changerStatut(parcours.getEmployeId(), StatutEmploye.INACTIF);
        }

        parcours.setDecisionPeriodeEssai(req.decision());
        parcours.setDateEvaluationEssai(LocalDate.now());
        parcours.setEvaluateurId(evaluateurId);
        parcours.setCommentaireEvaluation(req.commentaire());
        parcours.setDateFinReelle(LocalDate.now());
        return parcours;
    }

    public ParcoursIntegration terminer(Long parcoursId, String commentaire) {
        ParcoursIntegration parcours = trouver(parcoursId);
        if (parcours.getStatut() != StatutIntegration.EN_COURS) {
            throw new BusinessException("Seul un parcours EN_COURS peut être terminé.");
        }
        long restantes = tacheRepo.countByParcoursIdAndObligatoireTrueAndStatutNot(parcoursId, StatutTache.TERMINEE);
        if (restantes > 0) {
            throw new BusinessException("Impossible de terminer : il reste " + restantes + " tâche(s) obligatoire(s) non terminée(s).");
        }
        parcours.setStatut(StatutIntegration.TERMINE);
        parcours.setDateFinReelle(LocalDate.now());
        if (commentaire != null && !commentaire.isBlank()) {
            parcours.setCommentaire(commentaire);
        }
        employeService.changerStatut(parcours.getEmployeId(), StatutEmploye.ACTIF);
        return parcours;
    }

    public ParcoursIntegration annuler(Long parcoursId, String commentaire) {
        ParcoursIntegration parcours = trouver(parcoursId);
        if (parcours.getStatut() != StatutIntegration.EN_COURS) {
            throw new BusinessException("Seul un parcours EN_COURS peut être annulé.");
        }
        parcours.setStatut(StatutIntegration.ANNULE);
        if (commentaire != null && !commentaire.isBlank()) {
            parcours.setCommentaire(commentaire);
        }
        return parcours;
    }

    private void genererTachesStandard(ParcoursIntegration parcours) {
        LocalDate debut = parcours.getDateDebut();
        creerTacheStandard(parcours.getId(), "Finaliser le dossier administratif et signer le contrat",
                "Vérifier les pièces d'identité, RIB et signature du contrat de travail.",
                CategorieTache.ADMINISTRATIF, null, debut.plusDays(2), true);
        creerTacheStandard(parcours.getId(), "Créer les accès informatiques et messagerie",
                "Compte email, accès ERP, VPN et outils collaboratifs.",
                CategorieTache.INFORMATIQUE, null, debut.plusDays(1), true);
        creerTacheStandard(parcours.getId(), "Remise du matériel de travail",
                "Ordinateur portable, badge d'accès et équipements nécessaires.",
                CategorieTache.MATERIEL, null, debut.plusDays(1), true);
        creerTacheStandard(parcours.getId(), "Accueil et présentation à l'équipe",
                "Présentation du service, des collègues et du tuteur d'intégration.",
                CategorieTache.EQUIPE, parcours.getTuteurId(), debut.plusDays(3), true);
        creerTacheStandard(parcours.getId(), "Point de suivi d'intégration (J+30)",
                "Bilan du premier mois avec le tuteur et le manager.",
                CategorieTache.FORMATION, parcours.getTuteurId(), debut.plusDays(30), false);
    }

    private void creerTacheStandard(Long parcoursId, String titre, String description,
                                    CategorieTache categorie, Long responsableId,
                                    LocalDate echeance, boolean obligatoire) {
        TacheIntegration t = new TacheIntegration();
        t.setParcoursId(parcoursId);
        t.setTitre(titre);
        t.setDescription(description);
        t.setCategorie(categorie);
        t.setResponsableId(responsableId);
        t.setDateEcheance(echeance);
        t.setObligatoire(obligatoire);
        tacheRepo.save(t);
    }
}
