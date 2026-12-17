package com.erp.rh.frais;

import com.erp.rh.commun.employe.RoleEmploye;
import com.erp.rh.commun.security.AccessControlService;
import com.erp.rh.commun.security.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/frais")
public class FraisController {

    private final FraisService service;
    private final AccessControlService accessControl;
    private final CurrentUserService currentUserService;

    public FraisController(FraisService service,
                           AccessControlService accessControl,
                           CurrentUserService currentUserService) {
        this.service = service;
        this.accessControl = accessControl;
        this.currentUserService = currentUserService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@accessControl.estSoiMeme(#req.employeId())")
    public NoteFraisResponse creer(@Valid @RequestBody NoteFraisRequest req) {
        return service.creer(req);
    }

    @GetMapping
    @PreAuthorize("#employeId == null or hasAnyRole('RH', 'DIRECTION', 'COMPTABILITE') or @accessControl.estSoiMemeOuSubordonne(#employeId)")
    public List<NoteFraisResumeResponse> lister(@RequestParam(required = false) Long employeId,
                                                @RequestParam(required = false) StatutNoteFrais statut) {
        List<NoteFrais> notes;
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.DIRECTION, RoleEmploye.COMPTABILITE)) {
            notes = service.lister(employeId, statut);
        } else if (currentUserService.hasAnyRole(RoleEmploye.MANAGER)) {
            notes = service.lister(employeId, statut).stream()
                    .filter(n -> accessControl.estSoiMemeOuSubordonne(n.getEmployeId()))
                    .toList();
        } else {
            notes = service.lister(currentUserService.getCurrentEmployeId(), statut);
        }
        return notes.stream().map(NoteFraisResumeResponse::depuis).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("@accessControl.peutConsulterNoteFrais(#id)")
    public NoteFraisResponse trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @PostMapping("/{id}/lignes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@accessControl.estProprietaireNoteFrais(#id)")
    public NoteFraisResponse ajouterLigne(@PathVariable Long id, @Valid @RequestBody LigneFraisRequest req) {
        return service.ajouterLigne(id, req);
    }

    @DeleteMapping("/{id}/lignes/{ligneId}")
    @PreAuthorize("@accessControl.estProprietaireNoteFrais(#id)")
    public NoteFraisResponse supprimerLigne(@PathVariable Long id, @PathVariable Long ligneId) {
        return service.supprimerLigne(id, ligneId);
    }

    @PutMapping("/{id}/soumettre")
    @PreAuthorize("@accessControl.estProprietaireNoteFrais(#id)")
    public NoteFraisResponse soumettre(@PathVariable Long id) {
        return service.soumettre(id);
    }

    @PutMapping("/{id}/approuver")
    @PreAuthorize("hasAnyRole('MANAGER', 'RH', 'DIRECTION') and @accessControl.peutApprouverNoteFrais(#id)")
    public NoteFraisResponse approuver(@PathVariable Long id, @Valid @RequestBody DecisionFraisRequest req) {
        return service.approuver(id, new DecisionFraisRequest(currentUserService.getCurrentEmployeId(), req.commentaire()));
    }

    @PutMapping("/{id}/refuser")
    @PreAuthorize("hasAnyRole('MANAGER', 'RH', 'DIRECTION', 'COMPTABILITE') and @accessControl.peutRefuserNoteFrais(#id)")
    public NoteFraisResponse refuser(@PathVariable Long id, @Valid @RequestBody DecisionFraisRequest req) {
        return service.refuser(id, new DecisionFraisRequest(currentUserService.getCurrentEmployeId(), req.commentaire()));
    }

    @PutMapping("/{id}/valider-comptabilite")
    @PreAuthorize("hasAnyRole('COMPTABILITE', 'DIRECTION')")
    public NoteFraisResponse validerComptabilite(@PathVariable Long id, @Valid @RequestBody DecisionFraisRequest req) {
        return service.validerComptabilite(id, new DecisionFraisRequest(currentUserService.getCurrentEmployeId(), req.commentaire()));
    }

    @PutMapping("/{id}/annuler")
    @PreAuthorize("@accessControl.estProprietaireNoteFrais(#id)")
    public NoteFraisResponse annuler(@PathVariable Long id) {
        return service.annuler(id);
    }
}
