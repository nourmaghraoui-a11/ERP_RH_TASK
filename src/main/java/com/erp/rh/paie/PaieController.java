package com.erp.rh.paie;

import com.erp.rh.commun.employe.RoleEmploye;
import com.erp.rh.commun.security.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/api/paie")
public class PaieController {

    private final PaieService service;
    private final CurrentUserService currentUserService;

    public PaieController(PaieService service, CurrentUserService currentUserService) {
        this.service = service;
        this.currentUserService = currentUserService;
    }

    // --- Profils salariaux

    @PutMapping("/profils")
    @PreAuthorize("hasAnyRole('RH', 'COMPTABILITE', 'DIRECTION')")
    public ProfilSalarialResponse definirProfil(@Valid @RequestBody ProfilSalarialRequest req) {
        return ProfilSalarialResponse.depuis(service.definirProfil(req));
    }

    @GetMapping("/profils/{employeId}")
    @PreAuthorize("hasAnyRole('RH', 'COMPTABILITE', 'DIRECTION') or @accessControl.estSoiMeme(#employeId)")
    public ProfilSalarialResponse trouverProfil(@PathVariable Long employeId) {
        return ProfilSalarialResponse.depuis(service.trouverProfil(employeId));
    }

    // --- Bulletins

    @PostMapping("/bulletins")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('RH', 'COMPTABILITE', 'DIRECTION')")
    public BulletinPaieResponse generer(@Valid @RequestBody GenererBulletinRequest req) {
        return BulletinPaieResponse.depuis(service.genererBulletin(req));
    }

    @PostMapping("/bulletins/lot")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('RH', 'COMPTABILITE', 'DIRECTION')")
    public LotPaieResponse genererLot(@Valid @RequestBody LotPaieRequest req) {
        return service.genererLot(req);
    }

    @GetMapping("/bulletins")
    @PreAuthorize("#employeId == null or hasAnyRole('RH', 'COMPTABILITE', 'DIRECTION') or @accessControl.estSoiMeme(#employeId)")
    public List<BulletinPaieResponse> lister(@RequestParam(required = false) Long employeId,
                                             @RequestParam(required = false) Integer annee,
                                             @RequestParam(required = false) Integer mois,
                                             @RequestParam(required = false) StatutBulletin statut) {
        List<BulletinPaie> bulletins;
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.COMPTABILITE, RoleEmploye.DIRECTION)) {
            bulletins = service.lister(employeId, annee, mois, statut);
        } else {
            bulletins = service.lister(currentUserService.getCurrentEmployeId(), annee, mois, statut);
        }
        return bulletins.stream().map(BulletinPaieResponse::depuis).toList();
    }

    @GetMapping("/bulletins/{id}")
    @PreAuthorize("@accessControl.peutConsulterBulletin(#id)")
    public BulletinPaieResponse trouver(@PathVariable Long id) {
        return BulletinPaieResponse.depuis(service.trouver(id));
    }

    @PutMapping("/bulletins/{id}/a-corriger")
    @PreAuthorize("hasAnyRole('COMPTABILITE', 'DIRECTION')")
    public BulletinPaieResponse renvoyerACorriger(@PathVariable Long id,
                                                  @Valid @RequestBody DecisionBulletinRequest req) {
        return BulletinPaieResponse.depuis(
                service.renvoyerACorriger(id, req.commentaire(), currentUserService.getCurrentEmployeId()));
    }

    @PutMapping("/bulletins/{id}/corriger")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public BulletinPaieResponse corriger(@PathVariable Long id,
                                         @RequestParam(required = false) BigDecimal primeExceptionnelle) {
        return BulletinPaieResponse.depuis(service.corrigerEtRegenerer(id, primeExceptionnelle));
    }

    @PutMapping("/bulletins/{id}/valider")
    @PreAuthorize("hasAnyRole('COMPTABILITE', 'DIRECTION')")
    public BulletinPaieResponse valider(@PathVariable Long id) {
        return BulletinPaieResponse.depuis(service.valider(id));
    }

    @PutMapping("/bulletins/{id}/payer")
    @PreAuthorize("hasAnyRole('COMPTABILITE', 'DIRECTION')")
    public BulletinPaieResponse payer(@PathVariable Long id) {
        return BulletinPaieResponse.depuis(service.payer(id));
    }

    @DeleteMapping("/bulletins/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('RH', 'COMPTABILITE', 'DIRECTION')")
    public void supprimer(@PathVariable Long id) {
        service.supprimer(id);
    }

    // --- Synthèse mensuelle (masse salariale)

    @GetMapping("/synthese")
    @PreAuthorize("hasAnyRole('COMPTABILITE', 'DIRECTION', 'RH')")
    public SynthesePaieResponse synthese(@RequestParam int annee, @RequestParam int mois) {
        return service.synthese(annee, mois);
    }
}
