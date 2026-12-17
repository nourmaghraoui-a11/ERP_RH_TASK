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
    public ParcoursIntegrationResponse demarrer(@Valid @RequestBody ParcoursIntegrationRequest req) {
        return ParcoursIntegrationResponse.depuis(service.demarrer(req));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public List<ParcoursIntegrationResponse> lister(@RequestParam(required = false) StatutIntegration statut) {
        return service.listerParcours(statut).stream()
                .map(ParcoursIntegrationResponse::depuis)
                .toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("@accessControl.peutConsulterIntegration(#id)")
    public ParcoursIntegrationResponse trouver(@PathVariable Long id) {
        return ParcoursIntegrationResponse.depuis(service.trouver(id));
    }

    @GetMapping("/employe/{employeId}")
    @PreAuthorize("@accessControl.estSoiMemeOuManagerOuRh(#employeId)")
    public ParcoursIntegrationResponse trouverParEmploye(@PathVariable Long employeId) {
        return ParcoursIntegrationResponse.depuis(service.trouverParEmploye(employeId));
    }

    @GetMapping("/{id}/progression")
    @PreAuthorize("@accessControl.peutConsulterIntegration(#id)")
    public ProgressionIntegrationResponse progression(@PathVariable Long id) {
        return service.calculerProgression(id);
    }

    @PostMapping("/{id}/taches")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public TacheIntegrationResponse ajouterTache(@PathVariable Long id, @Valid @RequestBody TacheIntegrationRequest req) {
        return TacheIntegrationResponse.depuis(service.ajouterTache(id, req));
    }

    @GetMapping("/{id}/taches")
    @PreAuthorize("@accessControl.peutConsulterIntegration(#id)")
    public List<TacheIntegrationResponse> listerTaches(@PathVariable Long id) {
        return service.listerTaches(id).stream()
                .map(TacheIntegrationResponse::depuis)
                .toList();
    }

    @PutMapping("/{id}/taches/{tacheId}/statut")
    @PreAuthorize("@accessControl.peutConsulterIntegration(#id)")
    public TacheIntegrationResponse changerStatutTache(@PathVariable Long id,
                                                         @PathVariable Long tacheId,
                                                         @RequestParam StatutTache statut) {
        return TacheIntegrationResponse.depuis(service.changerStatutTache(id, tacheId, statut));
    }

    @PutMapping("/{id}/evaluer-essai")
    @PreAuthorize("hasAnyRole('MANAGER', 'DIRECTION') and @accessControl.peutEvaluerIntegration(#id)")
    public ParcoursIntegrationResponse evaluerPeriodeEssai(@PathVariable Long id,
                                                           @Valid @RequestBody EvaluationPeriodeEssaiRequest req) {
        return ParcoursIntegrationResponse.depuis(
                service.evaluerPeriodeEssai(id, req, currentUserService.getCurrentEmployeId()));
    }

    @PutMapping("/{id}/terminer")
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public ParcoursIntegrationResponse terminer(@PathVariable Long id,
                                                @RequestParam(required = false) String commentaire) {
        return ParcoursIntegrationResponse.depuis(service.terminer(id, commentaire));
    }

    @PutMapping("/{id}/annuler")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public ParcoursIntegrationResponse annuler(@PathVariable Long id,
                                               @RequestParam(required = false) String commentaire) {
        return ParcoursIntegrationResponse.depuis(service.annuler(id, commentaire));
    }
}
