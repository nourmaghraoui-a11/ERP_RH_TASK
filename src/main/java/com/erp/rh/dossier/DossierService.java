package com.erp.rh.dossier;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class DossierService {

    private final DossierEmployeRepository dossierRepo;
    private final DocumentEmployeRepository documentRepo;

    public DossierService(DossierEmployeRepository dossierRepo, DocumentEmployeRepository documentRepo) {
        this.dossierRepo = dossierRepo;
        this.documentRepo = documentRepo;
    }

    public DossierEmploye creer(DossierRequest req) {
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
        DocumentEmploye doc = new DocumentEmploye();
        doc.setDossierId(dossierId);
        doc.setTypeDocument(req.typeDocument());
        doc.setNomFichier(req.nomFichier());
        doc.setChemin(req.chemin());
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