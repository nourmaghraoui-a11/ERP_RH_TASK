package com.erp.rh.recrutement;

import com.erp.rh.commun.employe.Employe;
import com.erp.rh.commun.employe.EmployeRequest;
import com.erp.rh.commun.employe.EmployeResponse;
import com.erp.rh.commun.employe.EmployeService;
import com.erp.rh.commun.employe.RoleEmploye;
import com.erp.rh.commun.employe.StatutEmploye;
import com.erp.rh.commun.exception.BusinessException;
import com.erp.rh.commun.exception.ConflictException;
import com.erp.rh.commun.exception.ResourceNotFoundException;
import com.erp.rh.dossier.DossierEmploye;
import com.erp.rh.dossier.DossierEmployeResponse;
import com.erp.rh.dossier.DossierRequest;
import com.erp.rh.dossier.DossierService;
import com.erp.rh.integration.IntegrationService;
import com.erp.rh.integration.ParcoursIntegration;
import com.erp.rh.integration.ParcoursIntegrationRequest;
import com.erp.rh.integration.ParcoursIntegrationResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Transactional
public class RecrutementService {

    private static final int DUREE_INTEGRATION_PAR_DEFAUT_JOURS = 30;
    private static final Map<StatutCandidature, Set<StatutCandidature>> TRANSITIONS_CANDIDATURE = Map.of(
            StatutCandidature.RECUE, Set.of(StatutCandidature.PRESELECTIONNEE, StatutCandidature.REFUSEE, StatutCandidature.RETIREE),
            StatutCandidature.PRESELECTIONNEE, Set.of(StatutCandidature.ENTRETIEN, StatutCandidature.OFFRE_ENVOYEE, StatutCandidature.REFUSEE, StatutCandidature.RETIREE),
            StatutCandidature.ENTRETIEN, Set.of(StatutCandidature.OFFRE_ENVOYEE, StatutCandidature.REFUSEE, StatutCandidature.RETIREE),
            StatutCandidature.OFFRE_ENVOYEE, Set.of(StatutCandidature.OFFRE_ACCEPTEE, StatutCandidature.OFFRE_REFUSEE, StatutCandidature.RETIREE),
            StatutCandidature.OFFRE_ACCEPTEE, Set.of(StatutCandidature.CONTRAT_SIGNE, StatutCandidature.RETIREE)
    );

    private final OffreEmploiRepository offreRepo;
    private final CandidatRepository candidatRepo;
    private final CandidatureRepository candidatureRepo;
    private final EntretienRepository entretienRepo;
    private final EmployeService employeService;
    private final DossierService dossierService;
    private final IntegrationService integrationService;

    public RecrutementService(OffreEmploiRepository offreRepo,
                              CandidatRepository candidatRepo,
                              CandidatureRepository candidatureRepo,
                              EntretienRepository entretienRepo,
                              EmployeService employeService,
                              DossierService dossierService,
                              IntegrationService integrationService) {
        this.offreRepo = offreRepo;
        this.candidatRepo = candidatRepo;
        this.candidatureRepo = candidatureRepo;
        this.entretienRepo = entretienRepo;
        this.employeService = employeService;
        this.dossierService = dossierService;
        this.integrationService = integrationService;
    }

    // --- Offres d'emploi ---

    public OffreEmploi creerOffre(OffreEmploiRequest req) {
        validerFourchetteSalaire(req);
        if (req.responsableId() != null) {
            employeService.trouver(req.responsableId());
        }
        OffreEmploi offre = new OffreEmploi();
        appliquerOffre(offre, req);
        return offreRepo.save(offre);
    }

    @Transactional(readOnly = true)
    public List<OffreEmploi> listerOffres(String departement, StatutOffre statut) {
        if (departement != null && statut != null) {
            return offreRepo.findByDepartementAndStatut(departement, statut);
        }
        if (departement != null) {
            return offreRepo.findByDepartement(departement);
        }
        if (statut != null) {
            return offreRepo.findByStatut(statut);
        }
        return offreRepo.findAll();
    }

    @Transactional(readOnly = true)
    public OffreEmploi trouverOffre(Long id) {
        return offreRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Offre d'emploi introuvable : " + id));
    }

    public OffreEmploi modifierOffre(Long id, OffreEmploiRequest req) {
        validerFourchetteSalaire(req);
        OffreEmploi offre = trouverOffre(id);
        if (offre.getStatut() != StatutOffre.BROUILLON
                && offre.getStatut() != StatutOffre.REJETEE
                && offre.getStatut() != StatutOffre.SUSPENDUE) {
            throw new BusinessException("Seule une offre BROUILLON, REJETEE ou SUSPENDUE peut être modifiée.");
        }
        if (req.responsableId() != null) {
            employeService.trouver(req.responsableId());
        }
        appliquerOffre(offre, req);
        if (offre.getStatut() == StatutOffre.REJETEE) {
            offre.setStatut(StatutOffre.BROUILLON);
        }
        return offre;
    }

    public OffreEmploi soumettreOffre(Long id) {
        OffreEmploi offre = trouverOffre(id);
        if (offre.getStatut() != StatutOffre.BROUILLON) {
            throw new BusinessException("Seule une demande BROUILLON peut être soumise à la direction.");
        }
        offre.setStatut(StatutOffre.SOUMISE);
        offre.setDateSoumission(LocalDate.now());
        return offre;
    }

    public OffreEmploi approuverOffre(Long id, String commentaire, Long decideurId) {
        OffreEmploi offre = trouverOffre(id);
        if (offre.getStatut() != StatutOffre.SOUMISE) {
            throw new BusinessException("Seule une demande SOUMISE peut être approuvée par la direction.");
        }
        offre.setStatut(StatutOffre.APPROUVEE);
        offre.setCommentaireDirection(commentaire);
        offre.setDateDecisionDirection(LocalDate.now());
        offre.setDecideParId(decideurId);
        return offre;
    }

    public OffreEmploi rejeterOffre(Long id, String commentaire, Long decideurId) {
        if (commentaire == null || commentaire.isBlank()) {
            throw new BusinessException("Un motif est obligatoire pour rejeter une demande de recrutement.");
        }
        OffreEmploi offre = trouverOffre(id);
        if (offre.getStatut() != StatutOffre.SOUMISE) {
            throw new BusinessException("Seule une demande SOUMISE peut être rejetée par la direction.");
        }
        offre.setStatut(StatutOffre.REJETEE);
        offre.setCommentaireDirection(commentaire.trim());
        offre.setDateDecisionDirection(LocalDate.now());
        offre.setDecideParId(decideurId);
        return offre;
    }

    public OffreEmploi publierOffre(Long id) {
        OffreEmploi offre = trouverOffre(id);
        if (offre.getStatut() != StatutOffre.APPROUVEE && offre.getStatut() != StatutOffre.SUSPENDUE) {
            throw new BusinessException("Seule une offre APPROUVEE par la direction (ou SUSPENDUE) peut être publiée.");
        }
        offre.setStatut(StatutOffre.PUBLIEE);
        if (offre.getDatePublication() == null) {
            offre.setDatePublication(LocalDate.now());
        }
        return offre;
    }

    public OffreEmploi fermerOffre(Long id) {
        OffreEmploi offre = trouverOffre(id);
        if (offre.getStatut() == StatutOffre.FERMEE) {
            throw new BusinessException("Cette offre est déjà fermée.");
        }
        offre.setStatut(StatutOffre.FERMEE);
        offre.setDateCloture(LocalDate.now());
        return offre;
    }

    // --- Candidats ---

    public Candidat creerCandidat(CandidatRequest req) {
        String email = req.email().trim().toLowerCase();
        if (candidatRepo.existsByEmail(email)) {
            throw new ConflictException("Un candidat existe déjà avec l'email : " + email);
        }
        Candidat candidat = new Candidat();
        appliquerCandidat(candidat, req);
        return candidatRepo.save(candidat);
    }

    @Transactional(readOnly = true)
    public List<Candidat> listerCandidats() {
        return candidatRepo.findAll();
    }

    @Transactional(readOnly = true)
    public Candidat trouverCandidat(Long id) {
        return candidatRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidat introuvable : " + id));
    }

    // --- Candidatures ---

    public Candidature postuler(Long offreId, CandidatureRequest req) {
        OffreEmploi offre = trouverOffre(offreId);
        if (offre.getStatut() != StatutOffre.PUBLIEE) {
            throw new BusinessException("Impossible de postuler : l'offre n'est pas PUBLIEE.");
        }
        trouverCandidat(req.candidatId());
        if (candidatureRepo.existsByOffreIdAndCandidatId(offreId, req.candidatId())) {
            throw new ConflictException("Ce candidat a déjà postulé à cette offre.");
        }
        Candidature c = new Candidature();
        c.setOffreId(offreId);
        c.setCandidatId(req.candidatId());
        c.setLettreMotivation(req.lettreMotivation());
        return candidatureRepo.save(c);
    }

    @Transactional(readOnly = true)
    public List<Candidature> listerCandidaturesOffre(Long offreId, StatutCandidature statut) {
        trouverOffre(offreId);
        if (statut != null) {
            return candidatureRepo.findByOffreIdAndStatut(offreId, statut);
        }
        return candidatureRepo.findByOffreId(offreId);
    }

    @Transactional(readOnly = true)
    public List<Candidature> listerCandidaturesCandidat(Long candidatId) {
        trouverCandidat(candidatId);
        return candidatureRepo.findByCandidatId(candidatId);
    }

    @Transactional(readOnly = true)
    public Candidature trouverCandidature(Long id) {
        return candidatureRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature introuvable : " + id));
    }

    public Candidature changerStatutCandidature(Long candidatureId, StatutCandidature nouveauStatut, String commentaire) {
        if (nouveauStatut == null) {
            throw new BusinessException("Le nouveau statut est obligatoire.");
        }
        if (nouveauStatut == StatutCandidature.EMBAUCHEE) {
            throw new BusinessException("Utilisez l'endpoint d'embauche pour passer une candidature à EMBAUCHEE.");
        }
        Candidature c = trouverCandidature(candidatureId);
        Set<StatutCandidature> ciblesAutorisees = TRANSITIONS_CANDIDATURE.getOrDefault(c.getStatut(), Set.of());
        if (!ciblesAutorisees.contains(nouveauStatut)) {
            throw new BusinessException("Transition de candidature interdite : "
                    + c.getStatut() + " -> " + nouveauStatut);
        }
        c.setStatut(nouveauStatut);
        if (commentaire != null && !commentaire.isBlank()) {
            c.setCommentaireRh(commentaire);
        }
        return c;
    }

    // --- Entretiens ---

    public Entretien planifierEntretien(Long candidatureId, EntretienRequest req) {
        Candidature c = trouverCandidature(candidatureId);
        if (c.getStatut() == StatutCandidature.REFUSEE
                || c.getStatut() == StatutCandidature.RETIREE
                || c.getStatut() == StatutCandidature.EMBAUCHEE) {
            throw new BusinessException("Impossible de planifier un entretien pour une candidature au statut " + c.getStatut());
        }
        if (req.evaluateurId() != null) {
            employeService.trouver(req.evaluateurId());
        }
        Entretien e = new Entretien();
        e.setCandidatureId(candidatureId);
        e.setDateHeure(req.dateHeure());
        e.setTypeEntretien(req.typeEntretien());
        e.setEvaluateurId(req.evaluateurId());
        e.setLieuOuLien(req.lieuOuLien());
        Entretien saved = entretienRepo.save(e);

        if (c.getStatut() == StatutCandidature.RECUE || c.getStatut() == StatutCandidature.PRESELECTIONNEE) {
            c.setStatut(StatutCandidature.ENTRETIEN);
        }
        return saved;
    }

    @Transactional(readOnly = true)
    public List<Entretien> listerEntretiens(Long candidatureId) {
        trouverCandidature(candidatureId);
        return entretienRepo.findByCandidatureIdOrderByDateHeureAsc(candidatureId);
    }

    public Entretien evaluerEntretien(Long entretienId, EvaluationEntretienRequest req) {
        Entretien e = entretienRepo.findById(entretienId)
                .orElseThrow(() -> new ResourceNotFoundException("Entretien introuvable : " + entretienId));
        if (e.getStatut() == StatutEntretien.ANNULE) {
            throw new BusinessException("Un entretien annulé ne peut pas être évalué.");
        }
        e.setStatut(StatutEntretien.REALISE);
        e.setNote(req.note());
        e.setCompteRendu(req.compteRendu());
        return e;
    }

    public Entretien annulerEntretien(Long entretienId) {
        Entretien e = entretienRepo.findById(entretienId)
                .orElseThrow(() -> new ResourceNotFoundException("Entretien introuvable : " + entretienId));
        if (e.getStatut() != StatutEntretien.PLANIFIE) {
            throw new BusinessException("Seul un entretien PLANIFIE peut être annulé.");
        }
        e.setStatut(StatutEntretien.ANNULE);
        return e;
    }

    // --- Embauche -> Création Employé + Dossier + Parcours d'intégration ---

    public EmbaucheResponse embaucher(Long candidatureId, EmbaucheRequest req) {
        Candidature candidature = trouverCandidature(candidatureId);
        if (candidature.getStatut() == StatutCandidature.EMBAUCHEE) {
            throw new ConflictException("Ce candidat a déjà été embauché pour cette candidature.");
        }
        if (candidature.getStatut() != StatutCandidature.CONTRAT_SIGNE) {
            throw new BusinessException("L'embauche nécessite une offre acceptée et un contrat signé (statut actuel : "
                    + candidature.getStatut() + ").");
        }

        OffreEmploi offre = trouverOffre(candidature.getOffreId());
        if (offre.getStatut() != StatutOffre.PUBLIEE) {
            throw new BusinessException("L'embauche est impossible : l'offre n'est pas PUBLIEE (statut actuel : "
                    + offre.getStatut() + ").");
        }
        Candidat candidat = trouverCandidat(candidature.getCandidatId());

        String emailPro = (req.emailProfessionnel() != null && !req.emailProfessionnel().isBlank())
                ? req.emailProfessionnel().trim().toLowerCase()
                : candidat.getEmail();

        boolean lancerIntegration = !Boolean.FALSE.equals(req.demarrerIntegration());
        StatutEmploye statutInitial = lancerIntegration ? StatutEmploye.EN_INTEGRATION : StatutEmploye.ACTIF;

        Employe employe = employeService.creer(new EmployeRequest(
                null,
                candidat.getNom(),
                candidat.getPrenom(),
                emailPro,
                candidat.getTelephone(),
                offre.getPoste(),
                offre.getDepartement(),
                req.dateEmbauche(),
                req.managerId(),
                req.role() != null ? req.role() : RoleEmploye.EMPLOYE,
                statutInitial
        ));

        DossierEmploye dossier = dossierService.creer(new DossierRequest(
                employe.getId(),
                null,
                null,
                candidat.getTelephone(),
                null,
                null,
                offre.getPoste(),
                offre.getDepartement(),
                req.dateEmbauche(),
                offre.getTypeContrat()
        ));

        ParcoursIntegration integration = null;
        if (lancerIntegration) {
            int dureeJours = req.dureeIntegrationJours() != null
                    ? req.dureeIntegrationJours()
                    : DUREE_INTEGRATION_PAR_DEFAUT_JOURS;
            integration = integrationService.demarrer(new ParcoursIntegrationRequest(
                    employe.getId(),
                    req.tuteurIntegrationId(),
                    req.dateEmbauche(),
                    req.dateEmbauche().plusDays(dureeJours),
                    "Intégration initiée automatiquement suite à l'embauche sur l'offre : " + offre.getTitre(),
                    true
            ));
        }

        candidature.setStatut(StatutCandidature.EMBAUCHEE);

        long embauches = candidatureRepo.countByOffreIdAndStatut(offre.getId(), StatutCandidature.EMBAUCHEE);
        if (embauches >= offre.getNombrePostes()) {
            offre.setStatut(StatutOffre.POURVUE);
            offre.setDateCloture(LocalDate.now());
        }

        return new EmbaucheResponse(
                CandidatureResponse.depuis(candidature),
                EmployeResponse.depuis(employe),
                DossierEmployeResponse.depuis(dossier),
                integration == null ? null : ParcoursIntegrationResponse.depuis(integration)
        );
    }

    private void validerFourchetteSalaire(OffreEmploiRequest req) {
        if (req.salaireMin() != null && req.salaireMax() != null
                && req.salaireMax().compareTo(req.salaireMin()) < 0) {
            throw new BusinessException("Le salaire maximum doit être supérieur ou égal au salaire minimum.");
        }
    }

    private void appliquerOffre(OffreEmploi o, OffreEmploiRequest r) {
        o.setTitre(r.titre().trim());
        o.setDescription(r.description().trim());
        o.setPoste(r.poste().trim());
        o.setDepartement(r.departement().trim());
        o.setTypeContrat(r.typeContrat());
        o.setLieu(r.lieu());
        o.setSalaireMin(r.salaireMin());
        o.setSalaireMax(r.salaireMax());
        o.setNombrePostes(r.nombrePostes() != null ? r.nombrePostes() : 1);
        o.setResponsableId(r.responsableId());
        o.setDateCloture(r.dateCloture());
    }

    private void appliquerCandidat(Candidat c, CandidatRequest r) {
        c.setNom(r.nom().trim());
        c.setPrenom(r.prenom().trim());
        c.setEmail(r.email().trim().toLowerCase());
        c.setTelephone(r.telephone());
        c.setCvUrl(r.cvUrl());
        c.setLinkedinUrl(r.linkedinUrl());
        c.setCompetences(r.competences());
    }
}
