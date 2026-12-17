package com.erp.rh.integration;

import com.erp.rh.commun.security.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/integrations")
public class IntegrationController {

    private final IntegrationService service;
    private final CurrentUserService currentUserService;

    public IntegrationController(IntegrationService service, CurrentUserService currentUserService) {
        this.service = service;
        this.currentUserService = currentUserService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public ParcoursIntegration demarrer(@Valid @RequestBody ParcoursIntegrationRequest req) {
        return service.demarrer(req);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public List<ParcoursIntegration> lister(@RequestParam(required = false) StatutIntegration statut) {
        return service.listerParcours(statut);
    }

    @GetMapping("/{id}")
    @PreAuthorize("@accessControl.peutConsulterIntegration(#id)")
    public ParcoursIntegration trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @GetMapping("/employe/{employeId}")
    @PreAuthorize("@accessControl.estSoiMemeOuManagerOuRh(#employeId)")
    public ParcoursIntegration trouverParEmploye(@PathVariable Long employeId) {
        return service.trouverParEmploye(employeId);
    }

    @GetMapping("/{id}/progression")
    @PreAuthorize("@accessControl.peutConsulterIntegration(#id)")
    public ProgressionIntegrationResponse progression(@PathVariable Long id) {
        return service.calculerProgression(id);
    }

    @PostMapping("/{id}/taches")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public TacheIntegration ajouterTache(@PathVariable Long id, @Valid @RequestBody TacheIntegrationRequest req) {
        return service.ajouterTache(id, req);
    }

    @GetMapping("/{id}/taches")
    @PreAuthorize("@accessControl.peutConsulterIntegration(#id)")
    public List<TacheIntegration> listerTaches(@PathVariable Long id) {
        return service.listerTaches(id);
    }

    @PutMapping("/{id}/taches/{tacheId}/statut")
    @PreAuthorize("@accessControl.peutConsulterIntegration(#id)")
    public TacheIntegration changerStatutTache(@PathVariable Long id,
                                                 @PathVariable Long tacheId,
                                                 @RequestParam StatutTache statut) {
        return service.changerStatutTache(id, tacheId, statut);
    }

    @PutMapping("/{id}/evaluer-essai")
    @PreAuthorize("hasAnyRole('MANAGER', 'DIRECTION') and @accessControl.peutEvaluerIntegration(#id)")
    public ParcoursIntegration evaluerPeriodeEssai(@PathVariable Long id,
                                                   @Valid @RequestBody EvaluationPeriodeEssaiRequest req) {
        return service.evaluerPeriodeEssai(id, req, currentUserService.getCurrentEmployeId());
    }

    @PutMapping("/{id}/terminer")
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public ParcoursIntegration terminer(@PathVariable Long id,
                                        @RequestParam(required = false) String commentaire) {
        return service.terminer(id, commentaire);
    }

    @PutMapping("/{id}/annuler")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public ParcoursIntegration annuler(@PathVariable Long id,
                                       @RequestParam(required = false) String commentaire) {
        return service.annuler(id, commentaire);
    }
}
