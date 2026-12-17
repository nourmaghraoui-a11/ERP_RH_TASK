package com.erp.rh.dossier;

import com.erp.rh.commun.employe.RoleEmploye;
import com.erp.rh.commun.security.AccessControlService;
import com.erp.rh.commun.security.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/dossiers")
public class DossierController {

    private final DossierService service;
    private final AccessControlService accessControl;
    private final CurrentUserService currentUserService;

    public DossierController(DossierService service,
                             AccessControlService accessControl,
                             CurrentUserService currentUserService) {
        this.service = service;
        this.accessControl = accessControl;
        this.currentUserService = currentUserService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public DossierEmploye creer(@Valid @RequestBody DossierRequest req) {
        return service.creer(req);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public List<DossierEmploye> lister() {
        return service.lister();
    }

    @GetMapping("/{id}")
    @PreAuthorize("@accessControl.peutConsulterDossier(#id)")
    public DossierEmploye trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @GetMapping("/employe/{employeId}")
    @PreAuthorize("@accessControl.estSoiMemeOuManagerOuRh(#employeId)")
    public DossierEmploye trouverParEmploye(@PathVariable Long employeId) {
        return service.trouverParEmploye(employeId);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public DossierEmploye modifier(@PathVariable Long id, @Valid @RequestBody DossierRequest req) {
        return service.modifier(id, req);
    }

    @PostMapping("/{id}/documents")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public DocumentEmploye ajouterDocument(@PathVariable Long id, @Valid @RequestBody DocumentRequest req) {
        return service.ajouterDocument(id, req);
    }

    @GetMapping("/{id}/documents")
    @PreAuthorize("@accessControl.peutConsulterDossier(#id)")
    public List<DocumentEmploye> listerDocuments(@PathVariable Long id) {
        return service.listerDocuments(id);
    }

    @DeleteMapping("/{id}/documents/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public void supprimerDocument(@PathVariable Long id, @PathVariable Long documentId) {
        service.supprimerDocument(id, documentId);
    }

    // ------------------------------------------------------------------ Demandes de modification

    @PostMapping("/{id}/demandes-modification")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@accessControl.estProprietaireDossier(#id)")
    public DemandeModificationResponse soumettreModification(@PathVariable Long id,
                                                             @Valid @RequestBody DemandeModificationRequest req) {
        return service.soumettreModification(id, currentUserService.getCurrentEmployeId(), req);
    }

    @GetMapping("/demandes-modification")
    @PreAuthorize("#employeId == null or @accessControl.estSoiMemeOuManagerOuRh(#employeId)")
    public List<DemandeModificationResponse> listerDemandes(
            @RequestParam(required = false) Long employeId,
            @RequestParam(required = false) StatutModificationDossier statut) {
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.DIRECTION)) {
            return service.listerDemandes(employeId, statut);
        }
        if (currentUserService.hasAnyRole(RoleEmploye.MANAGER)) {
            return service.listerDemandes(employeId, statut).stream()
                    .filter(r -> accessControl.estSoiMemeOuSubordonne(r.demande().getEmployeId()))
                    .toList();
        }
        return service.listerDemandes(currentUserService.getCurrentEmployeId(), statut);
    }

    @GetMapping("/{id}/demandes-modification")
    @PreAuthorize("@accessControl.peutConsulterDossier(#id)")
    public List<DemandeModificationResponse> listerDemandesParDossier(@PathVariable Long id) {
        return service.listerDemandesParDossier(id);
    }

    @GetMapping("/demandes-modification/{demandeId}")
    @PreAuthorize("@accessControl.peutConsulterDemandeModification(#demandeId)")
    public DemandeModificationResponse trouverDemande(@PathVariable Long demandeId) {
        return service.trouverDemande(demandeId);
    }

    @PutMapping("/demandes-modification/{demandeId}/demander-complement")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public DemandeModificationResponse demanderComplement(@PathVariable Long demandeId,
                                                          @Valid @RequestBody DecisionModificationDossierRequest req) {
        return service.demanderComplement(demandeId, req.commentaire(), currentUserService.getCurrentEmployeId());
    }

    @PutMapping("/demandes-modification/{demandeId}/completer")
    @PreAuthorize("@accessControl.estProprietaireDemandeModification(#demandeId)")
    public DemandeModificationResponse completerDemande(@PathVariable Long demandeId,
                                                        @Valid @RequestBody ComplementDossierRequest req) {
        return service.completerDemande(demandeId, currentUserService.getCurrentEmployeId(), req);
    }

    @PutMapping("/demandes-modification/{demandeId}/valider")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public DemandeModificationResponse validerModification(@PathVariable Long demandeId,
                                                           @Valid @RequestBody(required = false) DecisionModificationDossierRequest req) {
        return service.validerModification(
                demandeId,
                req == null ? null : req.commentaire(),
                currentUserService.getCurrentEmployeId()
        );
    }

    @PutMapping("/demandes-modification/{demandeId}/refuser")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public DemandeModificationResponse refuserModification(@PathVariable Long demandeId,
                                                           @Valid @RequestBody DecisionModificationDossierRequest req) {
        return service.refuserModification(demandeId, req.commentaire(), currentUserService.getCurrentEmployeId());
    }
}
