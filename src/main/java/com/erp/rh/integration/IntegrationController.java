package com.erp.rh.integration;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/integrations")
public class IntegrationController {

    private final IntegrationService service;

    public IntegrationController(IntegrationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ParcoursIntegration demarrer(@Valid @RequestBody ParcoursIntegrationRequest req) {
        return service.demarrer(req);
    }

    @GetMapping
    public List<ParcoursIntegration> lister(@RequestParam(required = false) StatutIntegration statut) {
        return service.listerParcours(statut);
    }

    @GetMapping("/{id}")
    public ParcoursIntegration trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @GetMapping("/employe/{employeId}")
    public ParcoursIntegration trouverParEmploye(@PathVariable Long employeId) {
        return service.trouverParEmploye(employeId);
    }

    @GetMapping("/{id}/progression")
    public ProgressionIntegrationResponse progression(@PathVariable Long id) {
        return service.calculerProgression(id);
    }

    @PostMapping("/{id}/taches")
    @ResponseStatus(HttpStatus.CREATED)
    public TacheIntegration ajouterTache(@PathVariable Long id, @Valid @RequestBody TacheIntegrationRequest req) {
        return service.ajouterTache(id, req);
    }

    @GetMapping("/{id}/taches")
    public List<TacheIntegration> listerTaches(@PathVariable Long id) {
        return service.listerTaches(id);
    }

    @PutMapping("/{id}/taches/{tacheId}/statut")
    public TacheIntegration changerStatutTache(@PathVariable Long id,
                                                 @PathVariable Long tacheId,
                                                 @RequestParam StatutTache statut) {
        return service.changerStatutTache(id, tacheId, statut);
    }

    @PutMapping("/{id}/terminer")
    public ParcoursIntegration terminer(@PathVariable Long id,
                                        @RequestParam(required = false) String commentaire) {
        return service.terminer(id, commentaire);
    }

    @PutMapping("/{id}/annuler")
    public ParcoursIntegration annuler(@PathVariable Long id,
                                       @RequestParam(required = false) String commentaire) {
        return service.annuler(id, commentaire);
    }
}
