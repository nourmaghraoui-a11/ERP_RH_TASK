package com.erp.rh.paie;

import com.erp.rh.commun.employe.RoleEmploye;
import com.erp.rh.commun.security.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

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
    public ProfilSalarial definirProfil(@Valid @RequestBody ProfilSalarialRequest req) {
        return service.definirProfil(req);
    }

    @GetMapping("/profils/{employeId}")
    @PreAuthorize("hasAnyRole('RH', 'COMPTABILITE', 'DIRECTION') or @accessControl.estSoiMeme(#employeId)")
    public ProfilSalarial trouverProfil(@PathVariable Long employeId) {
        return service.trouverProfil(employeId);
    }

    // --- Bulletins

    @PostMapping("/bulletins")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('RH', 'COMPTABILITE', 'DIRECTION')")
    public BulletinPaie generer(@Valid @RequestBody GenererBulletinRequest req) {
        return service.genererBulletin(req);
    }

    @PostMapping("/bulletins/lot")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('RH', 'COMPTABILITE', 'DIRECTION')")
    public LotPaieResponse genererLot(@Valid @RequestBody LotPaieRequest req) {
        return service.genererLot(req);
    }

    @GetMapping("/bulletins")
    @PreAuthorize("#employeId == null or hasAnyRole('RH', 'COMPTABILITE', 'DIRECTION') or @accessControl.estSoiMeme(#employeId)")
    public List<BulletinPaie> lister(@RequestParam(required = false) Long employeId,
                                     @RequestParam(required = false) Integer annee,
                                     @RequestParam(required = false) Integer mois,
                                     @RequestParam(required = false) StatutBulletin statut) {
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.COMPTABILITE, RoleEmploye.DIRECTION)) {
            return service.lister(employeId, annee, mois, statut);
        }
        return service.lister(currentUserService.getCurrentEmployeId(), annee, mois, statut);
    }

    @GetMapping("/bulletins/{id}")
    @PreAuthorize("@accessControl.peutConsulterBulletin(#id)")
    public BulletinPaie trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @PutMapping("/bulletins/{id}/a-corriger")
    @PreAuthorize("hasAnyRole('COMPTABILITE', 'DIRECTION')")
    public BulletinPaie renvoyerACorriger(@PathVariable Long id,
                                          @Valid @RequestBody DecisionBulletinRequest req) {
        return service.renvoyerACorriger(id, req.commentaire(), currentUserService.getCurrentEmployeId());
    }

    @PutMapping("/bulletins/{id}/corriger")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public BulletinPaie corriger(@PathVariable Long id,
                                 @RequestParam(required = false) java.math.BigDecimal primeExceptionnelle) {
        return service.corrigerEtRegenerer(id, primeExceptionnelle);
    }

    @PutMapping("/bulletins/{id}/valider")
    @PreAuthorize("hasAnyRole('COMPTABILITE', 'DIRECTION')")
    public BulletinPaie valider(@PathVariable Long id) {
        return service.valider(id);
    }

    @PutMapping("/bulletins/{id}/payer")
    @PreAuthorize("hasAnyRole('COMPTABILITE', 'DIRECTION')")
    public BulletinPaie payer(@PathVariable Long id) {
        return service.payer(id);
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
