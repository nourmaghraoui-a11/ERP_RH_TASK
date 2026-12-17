package com.erp.rh.conges;

import com.erp.rh.commun.employe.RoleEmploye;
import com.erp.rh.commun.security.AccessControlService;
import com.erp.rh.commun.security.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/conges")
public class CongeController {

    private final CongeService service;
    private final AccessControlService accessControl;
    private final CurrentUserService currentUserService;

    public CongeController(CongeService service,
                           AccessControlService accessControl,
                           CurrentUserService currentUserService) {
        this.service = service;
        this.accessControl = accessControl;
        this.currentUserService = currentUserService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@accessControl.estSoiMeme(#req.employeId()) or hasRole('RH')")
    public DemandeConge demander(@Valid @RequestBody DemandeCongeRequest req) {
        return service.demander(req);
    }

    @GetMapping
    @PreAuthorize("#employeId == null or @accessControl.estSoiMemeOuManagerOuRh(#employeId)")
    public List<DemandeConge> lister(@RequestParam(required = false) Long employeId,
                                     @RequestParam(required = false) StatutConge statut) {
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.DIRECTION)) {
            return service.lister(employeId, statut);
        }
        if (currentUserService.hasAnyRole(RoleEmploye.MANAGER)) {
            return service.lister(employeId, statut).stream()
                    .filter(d -> accessControl.estSoiMemeOuSubordonne(d.getEmployeId()))
                    .toList();
        }
        return service.lister(currentUserService.getCurrentEmployeId(), statut);
    }

    @GetMapping("/{id}")
    @PreAuthorize("@accessControl.peutConsulterConge(#id)")
    public DemandeConge trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @PutMapping("/{id}/approuver")
    @PreAuthorize("hasAnyRole('MANAGER', 'RH', 'DIRECTION') and @accessControl.peutDeciderConge(#id)")
    public DemandeConge approuver(@PathVariable Long id,
                                  @Valid @RequestBody(required = false) DecisionCongeRequest req) {
        return service.approuver(id, req == null ? null : req.commentaire());
    }

    @PutMapping("/{id}/refuser")
    @PreAuthorize("hasAnyRole('MANAGER', 'RH', 'DIRECTION') and @accessControl.peutDeciderConge(#id)")
    public DemandeConge refuser(@PathVariable Long id,
                                @Valid @RequestBody(required = false) DecisionCongeRequest req) {
        return service.refuser(id, req == null ? null : req.commentaire());
    }

    @PutMapping("/{id}/annuler")
    @PreAuthorize("@accessControl.estProprietaireCongeOuRh(#id)")
    public DemandeConge annuler(@PathVariable Long id) {
        return service.annuler(id);
    }

    @GetMapping("/solde/{employeId}")
    @PreAuthorize("@accessControl.estSoiMemeOuManagerOuRh(#employeId)")
    public SoldeCongeResponse solde(@PathVariable Long employeId,
                                    @RequestParam(defaultValue = "#{T(java.time.Year).now().getValue()}") int annee) {
        return service.solde(employeId, annee);
    }
}
