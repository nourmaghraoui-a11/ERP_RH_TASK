package com.erp.rh.dossier;

import com.erp.rh.commun.employe.EmployeService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
@Transactional
public class DossierService {

    private static final Set<StatutModificationDossier> STATUTS_ACTIFS = Set.of(
            StatutModificationDossier.EN_ATTENTE,
            StatutModificationDossier.COMPLEMENT_DEMANDE
    );

    private final DossierEmployeRepository dossierRepo;
    private final DocumentEmployeRepository documentRepo;
    private final DemandeModificationDossierRepository demandeRepo;
    private final JustificatifModificationDossierRepository justificatifRepo;
    private final EmployeService employeService;

    public DossierService(DossierEmployeRepository dossierRepo,
                          DocumentEmployeRepository documentRepo,
                          DemandeModificationDossierRepository demandeRepo,
                          JustificatifModificationDossierRepository justificatifRepo,
                          EmployeService employeService) {
        this.dossierRepo = dossierRepo;
        this.documentRepo = documentRepo;
        this.demandeRepo = demandeRepo;
        this.justificatifRepo = justificatifRepo;
        this.employeService = employeService;
    }

    public DossierEmploye creer(DossierRequest req) {
        employeService.trouver(req.employeId());
        if (dossierRepo.existsByEmployeId(req.employeId())) {
            throw new DossierException("Un dossier existe déjà pour l'employé " + req.employeId());
        }
        DossierEmploye dossier = new DossierEmploye();
        dossier.setEmployeId(req.employeId());
        appliquer(dossier, req);
        return dossierRepo.save(dossier);
    }

    @Transactional(readOnly = true)
    public List<DossierEmploye> lister() {
        return dossierRepo.findAll();
    }

    @Transactional(readOnly = true)
    public DossierEmploye trouver(Long id) {
        return dossierRepo.findById(id)
                .orElseThrow(() -> new DossierIntrouvableException("Dossier introuvable : " + id));
    }

    @Transactional(readOnly = true)
    public DossierEmploye trouverParEmploye(Long employeId) {
        employeService.trouver(employeId);
        return dossierRepo.findByEmployeId(employeId)
                .orElseThrow(() -> new DossierIntrouvableException("Aucun dossier pour l'employé " + employeId));
    }

    public DossierEmploye modifier(Long id, DossierRequest req) {
        DossierEmploye dossier = trouver(id);
        if (!dossier.getEmployeId().equals(req.employeId())) {
            throw new DossierException("L'employé d'un dossier ne peut pas être changé.");
        }
        appliquer(dossier, req);
        return dossier;
    }

    public DocumentEmploye ajouterDocument(Long dossierId, DocumentRequest req) {
        trouver(dossierId);
        validerDocument(req);
        DocumentEmploye doc = new DocumentEmploye();
        doc.setDossierId(dossierId);
        doc.setTypeDocument(req.typeDocument());
        doc.setNomFichier(req.nomFichier().trim());
        doc.setChemin(normaliserChemin(req.chemin()));
        return documentRepo.save(doc);
    }

    @Transactional(readOnly = true)
    public List<DocumentEmploye> listerDocuments(Long dossierId) {
        trouver(dossierId);
        return documentRepo.findByDossierId(dossierId);
    }

    public void supprimerDocument(Long dossierId, Long documentId) {
        DocumentEmploye doc = documentRepo.findById(documentId)
                .orElseThrow(() -> new DossierIntrouvableException("Document introuvable : " + documentId));
        if (!doc.getDossierId().equals(dossierId)) {
            throw new DossierException("Ce document n'appartient pas à ce dossier.");
        }
        documentRepo.delete(doc);
    }

    // ------------------------------------------------------------------ Workflow demande de modification

    public DemandeModificationResponse soumettreModification(Long dossierId,
                                                             Long employeConnecteId,
                                                             DemandeModificationRequest req) {
        DossierEmploye dossier = trouver(dossierId);
        if (!dossier.getEmployeId().equals(employeConnecteId)) {
            throw new DossierException("Vous ne pouvez soumettre une demande que pour votre propre dossier.");
        }
        if (demandeRepo.existsByDossierIdAndStatutIn(dossierId, STATUTS_ACTIFS)) {
            throw new DossierException("Une demande de modification est déjà en cours pour ce dossier.");
        }
        boolean auMoinsUnJustificatif = req.justificatifs() != null && !req.justificatifs().isEmpty();
        boolean auMoinsUnChamp = req.dateNaissance() != null
                || req.adresse() != null
                || req.telephone() != null
                || req.contactUrgenceNom() != null
                || req.contactUrgenceTelephone() != null;
        if (!auMoinsUnChamp && !auMoinsUnJustificatif) {
            throw new DossierException("La demande doit contenir au moins un champ à modifier ou un justificatif.");
        }

        DemandeModificationDossier demande = new DemandeModificationDossier();
        demande.setDossierId(dossierId);
        demande.setEmployeId(employeConnecteId);
        demande.setDateNaissance(req.dateNaissance());
        demande.setAdresse(normaliserTexte(req.adresse()));
        demande.setTelephone(normaliserTexte(req.telephone()));
        demande.setContactUrgenceNom(normaliserTexte(req.contactUrgenceNom()));
        demande.setContactUrgenceTelephone(normaliserTexte(req.contactUrgenceTelephone()));
        demande.setMotif(req.motif().trim());
        DemandeModificationDossier saved = demandeRepo.save(demande);

        enregistrerJustificatifs(saved.getId(), req.justificatifs());
        return reponseDemande(saved);
    }

    public DemandeModificationResponse demanderComplement(Long demandeId, String commentaire, Long decideurId) {
        if (commentaire == null || commentaire.isBlank()) {
            throw new DossierException("Un commentaire est obligatoire pour demander un complément.");
        }
        DemandeModificationDossier demande = trouverEntiteDemande(demandeId);
        if (demande.getStatut() != StatutModificationDossier.EN_ATTENTE) {
            throw new DossierException("Seule une demande EN_ATTENTE peut faire l'objet d'une demande de complément.");
        }
        demande.setStatut(StatutModificationDossier.COMPLEMENT_DEMANDE);
        demande.setCommentaireRh(commentaire.trim());
        demande.setDecideParId(decideurId);
        demande.setDateDecision(LocalDate.now());
        return reponseDemande(demande);
    }

    public DemandeModificationResponse completerDemande(Long demandeId,
                                                        Long employeConnecteId,
                                                        ComplementDossierRequest req) {
        DemandeModificationDossier demande = trouverEntiteDemande(demandeId);
        if (!demande.getEmployeId().equals(employeConnecteId)) {
            throw new DossierException("Vous ne pouvez compléter que vos propres demandes.");
        }
        if (demande.getStatut() != StatutModificationDossier.COMPLEMENT_DEMANDE) {
            throw new DossierException("Seule une demande au statut COMPLEMENT_DEMANDE peut être complétée.");
        }
        boolean aJustificatifs = req.justificatifs() != null && !req.justificatifs().isEmpty();
        boolean aMotif = req.motifComplement() != null && !req.motifComplement().isBlank();
        if (!aJustificatifs && !aMotif) {
            throw new DossierException("Veuillez fournir au moins un justificatif ou une précision.");
        }
        if (aMotif) {
            demande.setMotif(demande.getMotif() + " | Complément : " + req.motifComplement().trim());
        }
        enregistrerJustificatifs(demandeId, req.justificatifs());
        demande.setStatut(StatutModificationDossier.EN_ATTENTE);
        return reponseDemande(demande);
    }

    public DemandeModificationResponse validerModification(Long demandeId, String commentaire, Long decideurId) {
        DemandeModificationDossier demande = trouverEntiteDemande(demandeId);
        if (demande.getStatut() != StatutModificationDossier.EN_ATTENTE) {
            throw new DossierException("Seule une demande EN_ATTENTE peut être validée.");
        }
        DossierEmploye dossier = trouver(demande.getDossierId());
        if (demande.getDateNaissance() != null) {
            dossier.setDateNaissance(demande.getDateNaissance());
        }
        if (demande.getAdresse() != null) {
            dossier.setAdresse(demande.getAdresse());
        }
        if (demande.getTelephone() != null) {
            dossier.setTelephone(demande.getTelephone());
        }
        if (demande.getContactUrgenceNom() != null) {
            dossier.setContactUrgenceNom(demande.getContactUrgenceNom());
        }
        if (demande.getContactUrgenceTelephone() != null) {
            dossier.setContactUrgenceTelephone(demande.getContactUrgenceTelephone());
        }

        List<JustificatifModificationDossier> justificatifs = justificatifRepo.findByDemandeIdOrderByIdAsc(demandeId);
        for (JustificatifModificationDossier j : justificatifs) {
            DocumentEmploye doc = new DocumentEmploye();
            doc.setDossierId(dossier.getId());
            doc.setTypeDocument(j.getTypeDocument());
            doc.setNomFichier(j.getNomFichier());
            doc.setChemin(j.getChemin());
            documentRepo.save(doc);
        }

        demande.setStatut(StatutModificationDossier.VALIDEE);
        demande.setCommentaireRh(normaliserTexte(commentaire));
        demande.setDecideParId(decideurId);
        demande.setDateDecision(LocalDate.now());
        return DemandeModificationResponse.depuis(demande, justificatifs);
    }

    public DemandeModificationResponse refuserModification(Long demandeId, String commentaire, Long decideurId) {
        if (commentaire == null || commentaire.isBlank()) {
            throw new DossierException("Un commentaire est obligatoire pour refuser une demande de modification.");
        }
        DemandeModificationDossier demande = trouverEntiteDemande(demandeId);
        if (demande.getStatut() != StatutModificationDossier.EN_ATTENTE
                && demande.getStatut() != StatutModificationDossier.COMPLEMENT_DEMANDE) {
            throw new DossierException("Une demande déjà décidée ne peut plus être refusée.");
        }
        demande.setStatut(StatutModificationDossier.REFUSEE);
        demande.setCommentaireRh(commentaire.trim());
        demande.setDecideParId(decideurId);
        demande.setDateDecision(LocalDate.now());
        return reponseDemande(demande);
    }

    @Transactional(readOnly = true)
    public List<DemandeModificationResponse> listerDemandes(Long employeId, StatutModificationDossier statut) {
        List<DemandeModificationDossier> demandes;
        if (employeId != null && statut != null) {
            demandes = demandeRepo.findByEmployeIdAndStatutOrderByDateCreationDescIdDesc(employeId, statut);
        } else if (employeId != null) {
            demandes = demandeRepo.findByEmployeIdOrderByDateCreationDescIdDesc(employeId);
        } else if (statut != null) {
            demandes = demandeRepo.findByStatutOrderByDateCreationDescIdDesc(statut);
        } else {
            demandes = demandeRepo.findAllByOrderByDateCreationDescIdDesc();
        }
        return demandes.stream().map(this::reponseDemande).toList();
    }

    @Transactional(readOnly = true)
    public List<DemandeModificationResponse> listerDemandesParDossier(Long dossierId) {
        trouver(dossierId);
        return demandeRepo.findByDossierIdOrderByDateCreationDescIdDesc(dossierId)
                .stream().map(this::reponseDemande).toList();
    }

    @Transactional(readOnly = true)
    public DemandeModificationResponse trouverDemande(Long demandeId) {
        return reponseDemande(trouverEntiteDemande(demandeId));
    }

    // ------------------------------------------------------------------ Interne

    private DemandeModificationDossier trouverEntiteDemande(Long demandeId) {
        return demandeRepo.findById(demandeId)
                .orElseThrow(() -> new DossierIntrouvableException("Demande de modification introuvable : " + demandeId));
    }

    private void enregistrerJustificatifs(Long demandeId, List<DocumentRequest> justificatifs) {
        if (justificatifs == null) {
            return;
        }
        for (DocumentRequest req : justificatifs) {
            validerDocument(req);
            JustificatifModificationDossier j = new JustificatifModificationDossier();
            j.setDemandeId(demandeId);
            j.setTypeDocument(req.typeDocument());
            j.setNomFichier(req.nomFichier().trim());
            j.setChemin(normaliserChemin(req.chemin()));
            justificatifRepo.save(j);
        }
    }

    private void validerDocument(DocumentRequest req) {
        String nom = req.nomFichier().trim();
        if (nom.contains("..") || nom.contains("/") || nom.contains("\\") || nom.indexOf('\0') >= 0) {
            throw new DossierException("Nom de fichier justificatif invalide : " + nom);
        }
        String chemin = normaliserChemin(req.chemin());
        if (chemin != null && (chemin.contains("..") || chemin.contains("\\") || chemin.indexOf('\0') >= 0)) {
            throw new DossierException("Chemin de justificatif non autorisé.");
        }
    }

    private DemandeModificationResponse reponseDemande(DemandeModificationDossier demande) {
        return DemandeModificationResponse.depuis(
                demande,
                justificatifRepo.findByDemandeIdOrderByIdAsc(demande.getId())
        );
    }

    private static String normaliserChemin(String chemin) {
        return chemin == null || chemin.isBlank() ? null : chemin.trim();
    }

    private static String normaliserTexte(String texte) {
        return texte == null || texte.isBlank() ? null : texte.trim();
    }

    private void appliquer(DossierEmploye d, DossierRequest r) {
        d.setDateNaissance(r.dateNaissance());
        d.setAdresse(r.adresse());
        d.setTelephone(r.telephone());
        d.setContactUrgenceNom(r.contactUrgenceNom());
        d.setContactUrgenceTelephone(r.contactUrgenceTelephone());
        d.setPoste(r.poste());
        d.setDepartement(r.departement());
        d.setDateEmbauche(r.dateEmbauche());
        d.setTypeContrat(r.typeContrat());
    }
}
