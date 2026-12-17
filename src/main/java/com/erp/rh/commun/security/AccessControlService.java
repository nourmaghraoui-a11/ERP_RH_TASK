package com.erp.rh.commun.security;

import com.erp.rh.commun.employe.Employe;
import com.erp.rh.commun.employe.EmployeRepository;
import com.erp.rh.commun.employe.RoleEmploye;
import com.erp.rh.conges.DemandeConge;
import com.erp.rh.conges.DemandeCongeRepository;
import com.erp.rh.dossier.DemandeModificationDossier;
import com.erp.rh.dossier.DemandeModificationDossierRepository;
import com.erp.rh.dossier.DossierEmploye;
import com.erp.rh.dossier.DossierEmployeRepository;
import com.erp.rh.formation.InscriptionFormation;
import com.erp.rh.formation.InscriptionFormationRepository;
import com.erp.rh.frais.NoteFrais;
import com.erp.rh.frais.NoteFraisRepository;
import com.erp.rh.frais.StatutNoteFrais;
import com.erp.rh.integration.ParcoursIntegration;
import com.erp.rh.integration.ParcoursIntegrationRepository;
import com.erp.rh.paie.BulletinPaie;
import com.erp.rh.paie.BulletinPaieRepository;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service("accessControl")
public class AccessControlService {

    private final CurrentUserService currentUserService;
    private final EmployeRepository employeRepository;
    private final DemandeCongeRepository congeRepository;
    private final DossierEmployeRepository dossierRepository;
    private final DemandeModificationDossierRepository demandeModificationDossierRepository;
    private final InscriptionFormationRepository inscriptionRepository;
    private final NoteFraisRepository noteFraisRepository;
    private final BulletinPaieRepository bulletinRepository;
    private final ParcoursIntegrationRepository integrationRepository;

    public AccessControlService(CurrentUserService currentUserService,
                                EmployeRepository employeRepository,
                                DemandeCongeRepository congeRepository,
                                DossierEmployeRepository dossierRepository,
                                DemandeModificationDossierRepository demandeModificationDossierRepository,
                                InscriptionFormationRepository inscriptionRepository,
                                NoteFraisRepository noteFraisRepository,
                                BulletinPaieRepository bulletinRepository,
                                ParcoursIntegrationRepository integrationRepository) {
        this.currentUserService = currentUserService;
        this.employeRepository = employeRepository;
        this.congeRepository = congeRepository;
        this.dossierRepository = dossierRepository;
        this.demandeModificationDossierRepository = demandeModificationDossierRepository;
        this.inscriptionRepository = inscriptionRepository;
        this.noteFraisRepository = noteFraisRepository;
        this.bulletinRepository = bulletinRepository;
        this.integrationRepository = integrationRepository;
    }

    public boolean estSoiMeme(Long employeId) {
        return employeId != null && Objects.equals(currentUserService.getCurrentEmployeId(), employeId);
    }

    public boolean estSoiMemeOuSubordonne(Long employeId) {
        if (estSoiMeme(employeId)) {
            return true;
        }
        return estManagerDirectDe(employeId);
    }

    public boolean estSoiMemeOuManagerOuRh(Long employeId) {
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.DIRECTION)) {
            return true;
        }
        return estSoiMemeOuSubordonne(employeId);
    }

    public boolean estSoiMemeOuRhOuDirection(Long employeId) {
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.DIRECTION)) {
            return true;
        }
        return estSoiMeme(employeId);
    }

    public boolean estManagerDirectDe(Long employeId) {
        if (employeId == null || !currentUserService.hasAnyRole(RoleEmploye.MANAGER)) {
            return false;
        }
        Long currentId = currentUserService.getCurrentEmployeId();
        return employeRepository.findById(employeId)
                .map(Employe::getManagerId)
                .filter(managerId -> Objects.equals(managerId, currentId))
                .isPresent();
    }

    public boolean peutConsulterConge(Long congeId) {
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.DIRECTION)) {
            return true;
        }
        return congeRepository.findById(congeId)
                .map(d -> estSoiMemeOuSubordonne(d.getEmployeId()))
                .orElse(true);
    }

    public boolean peutDeciderConge(Long congeId) {
        DemandeConge d = congeRepository.findById(congeId).orElse(null);
        if (d == null) {
            return true;
        }
        if (estSoiMeme(d.getEmployeId())) {
            return false;
        }
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.DIRECTION)) {
            return true;
        }
        return estManagerDirectDe(d.getEmployeId());
    }

    public boolean estProprietaireCongeOuRh(Long congeId) {
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.DIRECTION)) {
            return true;
        }
        return congeRepository.findById(congeId)
                .map(d -> estSoiMeme(d.getEmployeId()))
                .orElse(true);
    }

    public boolean peutConsulterDossier(Long dossierId) {
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.DIRECTION)) {
            return true;
        }
        return dossierRepository.findById(dossierId)
                .map(DossierEmploye::getEmployeId)
                .map(this::estSoiMemeOuSubordonne)
                .orElse(true);
    }

    public boolean estProprietaireDossier(Long dossierId) {
        return dossierRepository.findById(dossierId)
                .map(DossierEmploye::getEmployeId)
                .map(this::estSoiMeme)
                .orElse(true);
    }

    public boolean peutConsulterDemandeModification(Long demandeId) {
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.DIRECTION)) {
            return true;
        }
        return demandeModificationDossierRepository.findById(demandeId)
                .map(DemandeModificationDossier::getEmployeId)
                .map(this::estSoiMemeOuSubordonne)
                .orElse(true);
    }

    public boolean estProprietaireDemandeModification(Long demandeId) {
        return demandeModificationDossierRepository.findById(demandeId)
                .map(DemandeModificationDossier::getEmployeId)
                .map(this::estSoiMeme)
                .orElse(true);
    }

    public boolean peutAnnulerInscription(Long inscriptionId) {
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.DIRECTION)) {
            return true;
        }
        return inscriptionRepository.findById(inscriptionId)
                .map(InscriptionFormation::getEmployeId)
                .map(this::estSoiMeme)
                .orElse(true);
    }

    public boolean peutDeciderFormation(Long inscriptionId) {
        InscriptionFormation inscription = inscriptionRepository.findById(inscriptionId).orElse(null);
        if (inscription == null) {
            return true;
        }
        if (estSoiMeme(inscription.getEmployeId())) {
            return false;
        }
        if (currentUserService.hasAnyRole(RoleEmploye.DIRECTION)) {
            return true;
        }
        return estManagerDirectDe(inscription.getEmployeId());
    }

    public boolean peutRefuserFormation(Long inscriptionId) {
        InscriptionFormation inscription = inscriptionRepository.findById(inscriptionId).orElse(null);
        if (inscription == null) {
            return true;
        }
        if (estSoiMeme(inscription.getEmployeId())) {
            return false;
        }
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.DIRECTION)) {
            return true;
        }
        return estManagerDirectDe(inscription.getEmployeId());
    }

    public boolean estProprietaireNoteFrais(Long noteId) {
        return noteFraisRepository.findById(noteId)
                .map(NoteFrais::getEmployeId)
                .map(this::estSoiMeme)
                .orElse(true);
    }

    public boolean peutConsulterNoteFrais(Long noteId) {
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.DIRECTION, RoleEmploye.COMPTABILITE)) {
            return true;
        }
        return noteFraisRepository.findById(noteId)
                .map(n -> estSoiMemeOuSubordonne(n.getEmployeId()))
                .orElse(true);
    }

    public boolean peutApprouverNoteFrais(Long noteId) {
        NoteFrais note = noteFraisRepository.findById(noteId).orElse(null);
        if (note == null) {
            return true;
        }
        if (estSoiMeme(note.getEmployeId())) {
            return false;
        }
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.DIRECTION)) {
            return true;
        }
        return estManagerDirectDe(note.getEmployeId());
    }

    public boolean peutRefuserNoteFrais(Long noteId) {
        NoteFrais note = noteFraisRepository.findById(noteId).orElse(null);
        if (note == null) {
            return true;
        }
        if (estSoiMeme(note.getEmployeId())) {
            return false;
        }
        if (note.getStatut() == StatutNoteFrais.APPROUVEE) {
            return currentUserService.hasAnyRole(RoleEmploye.COMPTABILITE, RoleEmploye.DIRECTION);
        }
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.DIRECTION)) {
            return true;
        }
        return estManagerDirectDe(note.getEmployeId());
    }

    public boolean peutConsulterBulletin(Long bulletinId) {
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.COMPTABILITE, RoleEmploye.DIRECTION)) {
            return true;
        }
        return bulletinRepository.findById(bulletinId)
                .map(BulletinPaie::getEmployeId)
                .map(this::estSoiMeme)
                .orElse(true);
    }

    public boolean peutConsulterIntegration(Long parcoursId) {
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.DIRECTION)) {
            return true;
        }
        ParcoursIntegration parcours = integrationRepository.findById(parcoursId).orElse(null);
        if (parcours == null) {
            return true;
        }
        return estSoiMemeOuSubordonne(parcours.getEmployeId())
                || estSoiMeme(parcours.getTuteurId());
    }

    public boolean peutEvaluerIntegration(Long parcoursId) {
        ParcoursIntegration parcours = integrationRepository.findById(parcoursId).orElse(null);
        if (parcours == null) {
            return true;
        }
        if (estSoiMeme(parcours.getEmployeId())) {
            return false;
        }
        if (currentUserService.hasAnyRole(RoleEmploye.DIRECTION)) {
            return true;
        }
        return estManagerDirectDe(parcours.getEmployeId());
    }
}
