package com.erp.rh.paie;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/paie")
public class PaieController {

    private final PaieService service;

    public PaieController(PaieService service) {
        this.service = service;
    }

    // --- Profils salariaux

    @PutMapping("/profils")
    public ProfilSalarial definirProfil(@Valid @RequestBody ProfilSalarialRequest req) {
        return service.definirProfil(req);
    }

    @GetMapping("/profils/{employeId}")
    public ProfilSalarial trouverProfil(@PathVariable Long employeId) {
        return service.trouverProfil(employeId);
    }

    // --- Bulletins

    @PostMapping("/bulletins")
    @ResponseStatus(HttpStatus.CREATED)
    public BulletinPaie generer(@Valid @RequestBody GenererBulletinRequest req) {
        return service.genererBulletin(req);
    }

    @PostMapping("/bulletins/lot")
    @ResponseStatus(HttpStatus.CREATED)
    public LotPaieResponse genererLot(@Valid @RequestBody LotPaieRequest req) {
        return service.genererLot(req);
    }

    @GetMapping("/bulletins")
    public List<BulletinPaie> lister(@RequestParam(required = false) Long employeId,
                                     @RequestParam(required = false) Integer annee,
                                     @RequestParam(required = false) Integer mois,
                                     @RequestParam(required = false) StatutBulletin statut) {
        return service.lister(employeId, annee, mois, statut);
    }

    @GetMapping("/bulletins/{id}")
    public BulletinPaie trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @PutMapping("/bulletins/{id}/valider")
    public BulletinPaie valider(@PathVariable Long id) {
        return service.valider(id);
    }

    @PutMapping("/bulletins/{id}/payer")
    public BulletinPaie payer(@PathVariable Long id) {
        return service.payer(id);
    }

    @DeleteMapping("/bulletins/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }

    // --- Synthèse mensuelle (masse salariale)

    @GetMapping("/synthese")
    public SynthesePaieResponse synthese(@RequestParam int annee, @RequestParam int mois) {
        return service.synthese(annee, mois);
    }
}
