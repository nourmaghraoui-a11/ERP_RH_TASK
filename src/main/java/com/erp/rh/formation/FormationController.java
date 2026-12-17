package com.erp.rh.formation;

import com.erp.rh.commun.security.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/formations")
public class FormationController {

    private final FormationService service;
    private final CurrentUserService currentUserService;

    public FormationController(FormationService service, CurrentUserService currentUserService) {
        this.service = service;
        this.currentUserService = currentUserService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public FormationResponse creer(@Valid @RequestBody FormationRequest req) {
        return FormationResponse.depuis(service.creer(req));
    }

    @GetMapping
    public List<FormationResponse> lister() {
        return service.lister().stream().map(FormationResponse::depuis).toList();
    }

    @GetMapping("/{id}")
    public FormationResponse trouver(@PathVariable Long id) {
        return FormationResponse.depuis(service.trouver(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public FormationResponse modifier(@PathVariable Long id, @Valid @RequestBody FormationRequest req) {
        return FormationResponse.depuis(service.modifier(id, req));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }

    @PostMapping("/{id}/demandes")
    @ResponseStatus(HttpStatus.CREATED)
    public InscriptionFormationResponse demander(@PathVariable Long id,
                                                 @Valid @RequestBody(required = false) DemandeFormationRequest req) {
        return InscriptionFormationResponse.depuis(
                service.demander(id, currentUserService.getCurrentEmployeId(), req == null ? null : req.motif()));
    }

    @PostMapping("/{id}/inscriptions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@accessControl.estSoiMeme(#req.employeId())")
    public InscriptionFormationResponse inscrire(@PathVariable Long id, @Valid @RequestBody InscriptionRequest req) {
        return InscriptionFormationResponse.depuis(
                service.demander(id, currentUserService.getCurrentEmployeId(), null));
    }

    @GetMapping("/{id}/inscriptions")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public List<InscriptionFormationResponse> inscriptions(@PathVariable Long id) {
        return service.inscriptionsDeFormation(id).stream()
                .map(InscriptionFormationResponse::depuis)
                .toList();
    }

    @GetMapping("/employe/{employeId}/inscriptions")
    @PreAuthorize("@accessControl.estSoiMemeOuManagerOuRh(#employeId)")
    public List<InscriptionFormationResponse> inscriptionsDeEmploye(@PathVariable Long employeId) {
        return service.inscriptionsDeEmploye(employeId).stream()
                .map(InscriptionFormationResponse::depuis)
                .toList();
    }

    @PutMapping("/inscriptions/{inscriptionId}/valider-manager")
    @PreAuthorize("hasAnyRole('MANAGER', 'DIRECTION') and @accessControl.peutDeciderFormation(#inscriptionId)")
    public InscriptionFormationResponse validerParManager(@PathVariable Long inscriptionId,
                                                          @Valid @RequestBody(required = false) DecisionFormationRequest req) {
        return InscriptionFormationResponse.depuis(service.validerParManager(
                inscriptionId,
                currentUserService.getCurrentEmployeId(),
                req == null ? null : req.commentaire()
        ));
    }

    @PutMapping("/inscriptions/{inscriptionId}/refuser")
    @PreAuthorize("hasAnyRole('MANAGER', 'RH', 'DIRECTION') and @accessControl.peutRefuserFormation(#inscriptionId)")
    public InscriptionFormationResponse refuser(@PathVariable Long inscriptionId,
                                                @Valid @RequestBody DecisionFormationRequest req) {
        return InscriptionFormationResponse.depuis(
                service.refuser(inscriptionId, currentUserService.getCurrentEmployeId(), req.commentaire()));
    }

    @PutMapping("/inscriptions/{inscriptionId}/inscrire")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public InscriptionFormationResponse inscrireDefinitivement(@PathVariable Long inscriptionId) {
        return InscriptionFormationResponse.depuis(
                service.inscrireApresBudget(inscriptionId, currentUserService.getCurrentEmployeId()));
    }

    @PutMapping("/inscriptions/{inscriptionId}/terminer")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public InscriptionFormationResponse terminer(@PathVariable Long inscriptionId) {
        return InscriptionFormationResponse.depuis(service.terminer(inscriptionId));
    }

    @PutMapping("/inscriptions/{inscriptionId}/annuler")
    @PreAuthorize("@accessControl.peutAnnulerInscription(#inscriptionId)")
    public InscriptionFormationResponse annuler(@PathVariable Long inscriptionId) {
        return InscriptionFormationResponse.depuis(service.annuler(inscriptionId));
    }
}
