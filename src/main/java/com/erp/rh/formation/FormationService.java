package com.erp.rh.formation;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class FormationService {

    private final FormationRepository formationRepo;
    private final InscriptionFormationRepository inscriptionRepo;

    public FormationService(FormationRepository formationRepo, InscriptionFormationRepository inscriptionRepo) {
        this.formationRepo = formationRepo;
        this.inscriptionRepo = inscriptionRepo;
    }

    public Formation creer(FormationRequest req) {
        verifierDates(req);
        Formation f = new Formation();
        appliquer(f, req);
        return formationRepo.save(f);
    }

    @Transactional(readOnly = true)
    public List<Formation> lister() {
        return formationRepo.findAll();
    }

    @Transactional(readOnly = true)
    public Formation trouver(Long id) {
        return formationRepo.findById(id)
                .orElseThrow(() -> new FormationIntrouvableException("Formation introuvable : " + id));
    }

    public Formation modifier(Long id, FormationRequest req) {
        verifierDates(req);
        Formation f = trouver(id);
        long inscrits = inscriptionRepo.countByFormationIdAndStatutNot(id, StatutInscription.ANNULE);
        if (req.placesMax() < inscrits) {
            throw new FormationException("Le nombre de places ne peut pas être inférieur au nombre d'inscrits (" + inscrits + ").");
        }
        appliquer(f, req);
        return f;
    }

    public void supprimer(Long id) {
        Formation f = trouver(id);
        formationRepo.delete(f);
    }

    public InscriptionFormation inscrire(Long formationId, Long employeId) {
        Formation f = trouver(formationId);
        if (inscriptionRepo.existsByFormationIdAndEmployeId(formationId, employeId)) {
            throw new FormationException("Cet employé est déjà inscrit à cette formation.");
        }
        long inscrits = inscriptionRepo.countByFormationIdAndStatutNot(formationId, StatutInscription.ANNULE);
        if (inscrits >= f.getPlacesMax()) {
            throw new FormationException("Il n'y a plus de places disponibles.");
        }
        InscriptionFormation i = new InscriptionFormation();
        i.setFormationId(formationId);
        i.setEmployeId(employeId);
        return inscriptionRepo.save(i);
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
        if (i.getStatut() != StatutInscription.INSCRIT) {
            throw new FormationException("Seule une inscription INSCRIT peut être annulée.");
        }
        i.setStatut(StatutInscription.ANNULE);
        return i;
    }

    private InscriptionFormation trouverInscription(Long id) {
        return inscriptionRepo.findById(id)
                .orElseThrow(() -> new FormationIntrouvableException("Inscription introuvable : " + id));
    }

    private void verifierDates(FormationRequest req) {
        if (req.dateFin().isBefore(req.dateDebut())) {
            throw new FormationException("La date de fin doit être après la date de début.");
        }
    }

    private void appliquer(Formation f, FormationRequest r) {
        f.setTitre(r.titre());
        f.setDescription(r.description());
        f.setDateDebut(r.dateDebut());
        f.setDateFin(r.dateFin());
        f.setDureeHeures(r.dureeHeures());
        f.setPlacesMax(r.placesMax());
    }
}