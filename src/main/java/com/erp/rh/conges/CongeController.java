package com.erp.rh.conges;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/conges")
public class CongeController {

    private final CongeService service;

    public CongeController(CongeService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DemandeConge demander(@Valid @RequestBody DemandeCongeRequest req) {
        return service.demander(req);
    }

    @GetMapping
    public List<DemandeConge> lister(@RequestParam(required = false) Long employeId,
                                     @RequestParam(required = false) StatutConge statut) {
        return service.lister(employeId, statut);
    }

    @GetMapping("/{id}")
    public DemandeConge trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @PutMapping("/{id}/approuver")
    public DemandeConge approuver(@PathVariable Long id,
                                  @Valid @RequestBody(required = false) DecisionCongeRequest req) {
        return service.approuver(id, req == null ? null : req.commentaire());
    }

    @PutMapping("/{id}/refuser")
    public DemandeConge refuser(@PathVariable Long id,
                                @Valid @RequestBody(required = false) DecisionCongeRequest req) {
        return service.refuser(id, req == null ? null : req.commentaire());
    }

    @PutMapping("/{id}/annuler")
    public DemandeConge annuler(@PathVariable Long id) {
        return service.annuler(id);
    }
    @GetMapping("/solde/{employeId}")
    public SoldeCongeResponse solde(@PathVariable Long employeId,
                                    @RequestParam(defaultValue = "#{T(java.time.Year).now().getValue()}") int annee) {
        return service.solde(employeId, annee);
    }
}