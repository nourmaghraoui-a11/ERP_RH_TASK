package com.erp.rh.frais;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/frais")
public class FraisController {

    private final FraisService service;

    public FraisController(FraisService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NoteFraisResponse creer(@Valid @RequestBody NoteFraisRequest req) {
        return service.creer(req);
    }

    @GetMapping
    public List<NoteFrais> lister(@RequestParam(required = false) Long employeId,
                                  @RequestParam(required = false) StatutNoteFrais statut) {
        return service.lister(employeId, statut);
    }

    @GetMapping("/{id}")
    public NoteFraisResponse trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @PostMapping("/{id}/lignes")
    @ResponseStatus(HttpStatus.CREATED)
    public NoteFraisResponse ajouterLigne(@PathVariable Long id, @Valid @RequestBody LigneFraisRequest req) {
        return service.ajouterLigne(id, req);
    }

    @DeleteMapping("/{id}/lignes/{ligneId}")
    public NoteFraisResponse supprimerLigne(@PathVariable Long id, @PathVariable Long ligneId) {
        return service.supprimerLigne(id, ligneId);
    }

    @PutMapping("/{id}/soumettre")
    public NoteFraisResponse soumettre(@PathVariable Long id) {
        return service.soumettre(id);
    }

    @PutMapping("/{id}/approuver")
    public NoteFraisResponse approuver(@PathVariable Long id, @Valid @RequestBody DecisionFraisRequest req) {
        return service.approuver(id, req);
    }

    @PutMapping("/{id}/refuser")
    public NoteFraisResponse refuser(@PathVariable Long id, @Valid @RequestBody DecisionFraisRequest req) {
        return service.refuser(id, req);
    }

    @PutMapping("/{id}/valider-comptabilite")
    public NoteFraisResponse validerComptabilite(@PathVariable Long id, @Valid @RequestBody DecisionFraisRequest req) {
        return service.validerComptabilite(id, req);
    }

    @PutMapping("/{id}/annuler")
    public NoteFraisResponse annuler(@PathVariable Long id) {
        return service.annuler(id);
    }
}
