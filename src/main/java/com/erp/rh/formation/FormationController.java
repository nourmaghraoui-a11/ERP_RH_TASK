package com.erp.rh.formation;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/formations")
public class FormationController {

    private final FormationService service;

    public FormationController(FormationService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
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
    public Formation modifier(@PathVariable Long id, @Valid @RequestBody FormationRequest req) {
        return service.modifier(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }

    @PostMapping("/{id}/inscriptions")
    @ResponseStatus(HttpStatus.CREATED)
    public InscriptionFormation inscrire(@PathVariable Long id, @Valid @RequestBody InscriptionRequest req) {
        return service.inscrire(id, req.employeId());
    }

    @GetMapping("/{id}/inscriptions")
    public List<InscriptionFormation> inscriptions(@PathVariable Long id) {
        return service.inscriptionsDeFormation(id);
    }

    @GetMapping("/employe/{employeId}/inscriptions")
    public List<InscriptionFormation> inscriptionsDeEmploye(@PathVariable Long employeId) {
        return service.inscriptionsDeEmploye(employeId);
    }

    @PutMapping("/inscriptions/{inscriptionId}/terminer")
    public InscriptionFormation terminer(@PathVariable Long inscriptionId) {
        return service.terminer(inscriptionId);
    }

    @PutMapping("/inscriptions/{inscriptionId}/annuler")
    public InscriptionFormation annuler(@PathVariable Long inscriptionId) {
        return service.annuler(inscriptionId);
    }
}