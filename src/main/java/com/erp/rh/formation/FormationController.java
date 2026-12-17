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
    public Formation creer(@Valid @RequestBody FormationRequest req) {
        return service.creer(req);
    }

    @GetMapping
    public List<Formation> lister() {
        return service.lister();
    }

    @GetMapping("/{id}")
    public Formation trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public Formation modifier(@PathVariable Long id, @Valid @RequestBody FormationRequest req) {
        return service.modifier(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }

    @PostMapping("/{id}/demandes")
    @ResponseStatus(HttpStatus.CREATED)
    public InscriptionFormation demander(@PathVariable Long id,
                                         @Valid @RequestBody(required = false) DemandeFormationRequest req) {
        return service.demander(id, currentUserService.getCurrentEmployeId(), req == null ? null : req.motif());
    }

    @PostMapping("/{id}/inscriptions")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@accessControl.estSoiMeme(#req.employeId())")
    public InscriptionFormation inscrire(@PathVariable Long id, @Valid @RequestBody InscriptionRequest req) {
        return service.demander(id, currentUserService.getCurrentEmployeId(), null);
    }

    @GetMapping("/{id}/inscriptions")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public List<InscriptionFormation> inscriptions(@PathVariable Long id) {
        return service.inscriptionsDeFormation(id);
    }

    @GetMapping("/employe/{employeId}/inscriptions")
    @PreAuthorize("@accessControl.estSoiMemeOuManagerOuRh(#employeId)")
    public List<InscriptionFormation> inscriptionsDeEmploye(@PathVariable Long employeId) {
        return service.inscriptionsDeEmploye(employeId);
    }

    @PutMapping("/inscriptions/{inscriptionId}/valider-manager")
    @PreAuthorize("hasAnyRole('MANAGER', 'DIRECTION') and @accessControl.peutDeciderFormation(#inscriptionId)")
    public InscriptionFormation validerParManager(@PathVariable Long inscriptionId,
                                                  @Valid @RequestBody(required = false) DecisionFormationRequest req) {
        return service.validerParManager(
                inscriptionId,
                currentUserService.getCurrentEmployeId(),
                req == null ? null : req.commentaire()
        );
    }

    @PutMapping("/inscriptions/{inscriptionId}/refuser")
    @PreAuthorize("hasAnyRole('MANAGER', 'RH', 'DIRECTION') and @accessControl.peutRefuserFormation(#inscriptionId)")
    public InscriptionFormation refuser(@PathVariable Long inscriptionId,
                                        @Valid @RequestBody DecisionFormationRequest req) {
        return service.refuser(inscriptionId, currentUserService.getCurrentEmployeId(), req.commentaire());
    }

    @PutMapping("/inscriptions/{inscriptionId}/inscrire")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public InscriptionFormation inscrireDefinitivement(@PathVariable Long inscriptionId) {
        return service.inscrireApresBudget(inscriptionId, currentUserService.getCurrentEmployeId());
    }

    @PutMapping("/inscriptions/{inscriptionId}/terminer")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public InscriptionFormation terminer(@PathVariable Long inscriptionId) {
        return service.terminer(inscriptionId);
    }

    @PutMapping("/inscriptions/{inscriptionId}/annuler")
    @PreAuthorize("@accessControl.peutAnnulerInscription(#inscriptionId)")
    public InscriptionFormation annuler(@PathVariable Long inscriptionId) {
        return service.annuler(inscriptionId);
    }
}
