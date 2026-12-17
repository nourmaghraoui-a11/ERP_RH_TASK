package com.erp.rh.frais;

import com.erp.rh.commun.employe.Employe;
import com.erp.rh.commun.employe.EmployeService;
import com.erp.rh.commun.employe.RoleEmploye;
import com.erp.rh.commun.exception.BusinessException;
import com.erp.rh.commun.exception.ResourceNotFoundException;
import com.erp.rh.simulation.ComptabiliteSimulee;
import com.erp.rh.simulation.GestionProjetSimulee;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class FraisService {

    private final NoteFraisRepository noteRepo;
    private final LigneFraisRepository ligneRepo;
    private final EmployeService employeService;
    private final GestionProjetSimulee gestionProjet;
    private final ComptabiliteSimulee comptabilite;

    public FraisService(NoteFraisRepository noteRepo,
                        LigneFraisRepository ligneRepo,
                        EmployeService employeService,
                        GestionProjetSimulee gestionProjet,
                        ComptabiliteSimulee comptabilite) {
        this.noteRepo = noteRepo;
        this.ligneRepo = ligneRepo;
        this.employeService = employeService;
        this.gestionProjet = gestionProjet;
        this.comptabilite = comptabilite;
    }

    // ------------------------------------------------------------------ Saisie

    public NoteFraisResponse creer(NoteFraisRequest req) {
        employeService.trouver(req.employeId());
        NoteFrais note = new NoteFrais();
        note.setEmployeId(req.employeId());
        note.setTitre(req.titre().trim());
        return reponse(noteRepo.save(note));
    }

    public NoteFraisResponse ajouterLigne(Long noteId, LigneFraisRequest req) {
        NoteFrais note = trouverNote(noteId);
        exigerStatut(note, StatutNoteFrais.BROUILLON, "Seule une note en BROUILLON peut être modifiée.");

        BigDecimal plafond = req.categorie().getPlafondParLigne();
        if (plafond != null && req.montant().compareTo(plafond) > 0) {
            throw new BusinessException("Le montant dépasse le plafond de " + plafond + " TND pour la catégorie "
                    + req.categorie() + ".");
        }
        String codeProjet = normaliser(req.codeProjet());
        if (codeProjet != null) {
            gestionProjet.verifierProjetActif(codeProjet);
        }

        LigneFrais ligne = new LigneFrais();
        ligne.setNoteFraisId(noteId);
        ligne.setDateDepense(req.dateDepense());
        ligne.setCategorie(req.categorie());
        ligne.setDescription(req.description().trim());
        ligne.setMontant(req.montant());
        ligne.setCodeProjet(codeProjet == null ? null : codeProjet.toUpperCase());
        ligne.setJustificatif(normaliser(req.justificatif()));
        ligneRepo.save(ligne);

        recalculerTotal(note);
        return reponse(note);
    }

    public NoteFraisResponse supprimerLigne(Long noteId, Long ligneId) {
        NoteFrais note = trouverNote(noteId);
        exigerStatut(note, StatutNoteFrais.BROUILLON, "Seule une note en BROUILLON peut être modifiée.");
        LigneFrais ligne = ligneRepo.findById(ligneId)
                .orElseThrow(() -> new ResourceNotFoundException("Ligne de frais introuvable : " + ligneId));
        if (!ligne.getNoteFraisId().equals(noteId)) {
            throw new BusinessException("Cette ligne n'appartient pas à la note " + noteId);
        }
        ligneRepo.delete(ligne);
        // On recalcule sans la ligne supprimée (le delete n'est pas encore flushé).
        note.setMontantTotal(total(ligneRepo.findByNoteFraisIdOrderByDateDepenseAscIdAsc(noteId), ligneId));
        return reponse(note);
    }

    public NoteFraisResponse soumettre(Long noteId) {
        NoteFrais note = trouverNote(noteId);
        exigerStatut(note, StatutNoteFrais.BROUILLON, "Seule une note en BROUILLON peut être soumise.");
        if (ligneRepo.countByNoteFraisId(noteId) == 0) {
            throw new BusinessException("Impossible de soumettre une note de frais sans aucune ligne.");
        }
        note.setStatut(StatutNoteFrais.SOUMISE);
        note.setDateSoumission(LocalDate.now());
        return reponse(note);
    }

    public NoteFraisResponse annuler(Long noteId) {
        NoteFrais note = trouverNote(noteId);
        if (note.getStatut() != StatutNoteFrais.BROUILLON && note.getStatut() != StatutNoteFrais.SOUMISE) {
            throw new BusinessException("Une note de frais " + note.getStatut() + " ne peut plus être annulée.");
        }
        note.setStatut(StatutNoteFrais.ANNULEE);
        return reponse(note);
    }

    // ------------------------------------------------------------------ Décisions

    /** Approbation par le manager direct de l'employé (ou par le RH / la direction). */
    public NoteFraisResponse approuver(Long noteId, DecisionFraisRequest req) {
        NoteFrais note = trouverNote(noteId);
        exigerStatut(note, StatutNoteFrais.SOUMISE, "Seule une note SOUMISE peut être approuvée.");
        verifierApprobateur(note, req.decideurId());
        note.setStatut(StatutNoteFrais.APPROUVEE);
        enregistrerDecision(note, req);
        return reponse(note);
    }

    /**
     * Refus : par le manager tant que la note est SOUMISE, par la comptabilité
     * quand elle est déjà APPROUVEE. Un motif est obligatoire.
     */
    public NoteFraisResponse refuser(Long noteId, DecisionFraisRequest req) {
        NoteFrais note = trouverNote(noteId);
        if (req.commentaire() == null || req.commentaire().isBlank()) {
            throw new BusinessException("Un motif est obligatoire pour refuser une note de frais.");
        }
        if (note.getStatut() == StatutNoteFrais.SOUMISE) {
            verifierApprobateur(note, req.decideurId());
        } else if (note.getStatut() == StatutNoteFrais.APPROUVEE) {
            verifierComptable(note, req.decideurId());
        } else {
            throw new BusinessException("Seule une note SOUMISE ou APPROUVEE peut être refusée.");
        }
        note.setStatut(StatutNoteFrais.REFUSEE);
        enregistrerDecision(note, req);
        return reponse(note);
    }

    /** Validation comptable : envoie l'écriture au module comptabilité simulé et impute les projets. */
    public NoteFraisResponse validerComptabilite(Long noteId, DecisionFraisRequest req) {
        NoteFrais note = trouverNote(noteId);
        exigerStatut(note, StatutNoteFrais.APPROUVEE, "Seule une note APPROUVEE par le manager peut être validée.");
        verifierComptable(note, req.decideurId());

        List<LigneFrais> lignes = ligneRepo.findByNoteFraisIdOrderByDateDepenseAscIdAsc(noteId);
        lignes.stream()
                .filter(l -> l.getCodeProjet() != null)
                .forEach(l -> gestionProjet.imputerFrais(l.getCodeProjet(), noteId, l.getMontant()));

        String reference = comptabilite.comptabiliserNoteFrais(noteId, note.getEmployeId(), note.getMontantTotal());
        note.setStatut(StatutNoteFrais.VALIDEE);
        note.setValidePar(req.decideurId());
        note.setDateValidation(LocalDate.now());
        note.setReferenceComptable(reference);
        return reponse(note);
    }

    // ------------------------------------------------------------------ Consultation

    @Transactional(readOnly = true)
    public List<NoteFrais> lister(Long employeId, StatutNoteFrais statut) {
        if (employeId != null && statut != null) {
            return noteRepo.findByEmployeIdAndStatutOrderByDateCreationDescIdDesc(employeId, statut);
        }
        if (employeId != null) {
            return noteRepo.findByEmployeIdOrderByDateCreationDescIdDesc(employeId);
        }
        if (statut != null) {
            return noteRepo.findByStatutOrderByDateCreationDescIdDesc(statut);
        }
        return noteRepo.findAllByOrderByDateCreationDescIdDesc();
    }

    @Transactional(readOnly = true)
    public NoteFraisResponse trouver(Long noteId) {
        return reponse(trouverNote(noteId));
    }

    // ------------------------------------------------------------------ API pour la paie

    /** Total des notes VALIDEES (comptabilité) qui n'ont pas encore été remboursées en paie. */
    @Transactional(readOnly = true)
    public BigDecimal montantARembourser(Long employeId) {
        return noteRepo.findByEmployeIdAndStatutAndBulletinPaieIdIsNull(employeId, StatutNoteFrais.VALIDEE)
                .stream()
                .map(NoteFrais::getMontantTotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(3);
    }

    /** Rattache les notes validées de l'employé au bulletin : elles ne seront plus proposées ailleurs. */
    public void reserverPourPaie(Long employeId, Long bulletinId) {
        noteRepo.findByEmployeIdAndStatutAndBulletinPaieIdIsNull(employeId, StatutNoteFrais.VALIDEE)
                .forEach(n -> n.setBulletinPaieId(bulletinId));
    }

    /** Annule la réservation (bulletin supprimé) : les notes redeviennent disponibles. */
    public void libererDeLaPaie(Long bulletinId) {
        noteRepo.findByBulletinPaieId(bulletinId).forEach(n -> n.setBulletinPaieId(null));
    }

    /** Appelé quand le bulletin est payé : les notes réservées passent REMBOURSEE. */
    public void marquerRemboursees(Long bulletinId) {
        noteRepo.findByBulletinPaieId(bulletinId).forEach(n -> {
            n.setStatut(StatutNoteFrais.REMBOURSEE);
            n.setDateRemboursement(LocalDate.now());
        });
    }

    // ------------------------------------------------------------------ Interne

    private NoteFrais trouverNote(Long id) {
        return noteRepo.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Note de frais introuvable : " + id));
    }

    private void exigerStatut(NoteFrais note, StatutNoteFrais attendu, String message) {
        if (note.getStatut() != attendu) {
            throw new BusinessException(message + " (statut actuel : " + note.getStatut() + ")");
        }
    }

    private void verifierApprobateur(NoteFrais note, Long decideurId) {
        if (decideurId.equals(note.getEmployeId())) {
            throw new BusinessException("Un employé ne peut pas traiter sa propre note de frais.");
        }
        Employe auteur = employeService.trouver(note.getEmployeId());
        Employe decideur = employeService.trouver(decideurId);
        boolean estManager = decideurId.equals(auteur.getManagerId());
        boolean estRhOuDirection = decideur.getRole() == RoleEmploye.RH || decideur.getRole() == RoleEmploye.DIRECTION;
        if (!estManager && !estRhOuDirection) {
            throw new BusinessException("Seul le manager de l'employé, le RH ou la direction peut traiter cette note.");
        }
    }

    private void verifierComptable(NoteFrais note, Long decideurId) {
        if (decideurId.equals(note.getEmployeId())) {
            throw new BusinessException("Un employé ne peut pas traiter sa propre note de frais.");
        }
        Employe decideur = employeService.trouver(decideurId);
        if (decideur.getRole() != RoleEmploye.COMPTABILITE && decideur.getRole() != RoleEmploye.DIRECTION) {
            throw new BusinessException("Seule la comptabilité (ou la direction) peut valider ou refuser à cette étape.");
        }
    }

    private void enregistrerDecision(NoteFrais note, DecisionFraisRequest req) {
        note.setDecideParId(req.decideurId());
        note.setDateDecision(LocalDate.now());
        note.setCommentaireDecision(req.commentaire());
    }

    private void recalculerTotal(NoteFrais note) {
        note.setMontantTotal(total(ligneRepo.findByNoteFraisIdOrderByDateDepenseAscIdAsc(note.getId()), null));
    }

    private BigDecimal total(List<LigneFrais> lignes, Long ligneIgnoree) {
        return lignes.stream()
                .filter(l -> ligneIgnoree == null || !ligneIgnoree.equals(l.getId()))
                .map(LigneFrais::getMontant)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(3);
    }

    private NoteFraisResponse reponse(NoteFrais note) {
        return new NoteFraisResponse(note, ligneRepo.findByNoteFraisIdOrderByDateDepenseAscIdAsc(note.getId()));
    }

    private static String normaliser(String texte) {
        return texte == null || texte.isBlank() ? null : texte.trim();
    }
}
