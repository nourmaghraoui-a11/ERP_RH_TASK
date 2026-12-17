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
    public DemandeCongeResponse demander(@Valid @RequestBody DemandeCongeRequest req) {
        return DemandeCongeResponse.depuis(service.demander(req));
    }

    @GetMapping
    @PreAuthorize("#employeId == null or @accessControl.estSoiMemeOuManagerOuRh(#employeId)")
    public List<DemandeCongeResponse> lister(@RequestParam(required = false) Long employeId,
                                             @RequestParam(required = false) StatutConge statut) {
        List<DemandeConge> demandes;
        if (currentUserService.hasAnyRole(RoleEmploye.RH, RoleEmploye.DIRECTION)) {
            demandes = service.lister(employeId, statut);
        } else if (currentUserService.hasAnyRole(RoleEmploye.MANAGER)) {
            demandes = service.lister(employeId, statut).stream()
                    .filter(d -> accessControl.estSoiMemeOuSubordonne(d.getEmployeId()))
                    .toList();
        } else {
            demandes = service.lister(currentUserService.getCurrentEmployeId(), statut);
        }
        return demandes.stream().map(DemandeCongeResponse::depuis).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("@accessControl.peutConsulterConge(#id)")
    public DemandeCongeResponse trouver(@PathVariable Long id) {
        return DemandeCongeResponse.depuis(service.trouver(id));
    }

    @PutMapping("/{id}/approuver")
    @PreAuthorize("hasAnyRole('MANAGER', 'RH', 'DIRECTION') and @accessControl.peutDeciderConge(#id)")
    public DemandeCongeResponse approuver(@PathVariable Long id,
                                          @Valid @RequestBody(required = false) DecisionCongeRequest req) {
        return DemandeCongeResponse.depuis(service.approuver(id, req == null ? null : req.commentaire()));
    }

    @PutMapping("/{id}/refuser")
    @PreAuthorize("hasAnyRole('MANAGER', 'RH', 'DIRECTION') and @accessControl.peutDeciderConge(#id)")
    public DemandeCongeResponse refuser(@PathVariable Long id,
                                        @Valid @RequestBody(required = false) DecisionCongeRequest req) {
        return DemandeCongeResponse.depuis(service.refuser(id, req == null ? null : req.commentaire()));
    }

    @PutMapping("/{id}/annuler")
    @PreAuthorize("@accessControl.estProprietaireCongeOuRh(#id)")
    public DemandeCongeResponse annuler(@PathVariable Long id) {
        return DemandeCongeResponse.depuis(service.annuler(id));
    }

    @GetMapping("/solde/{employeId}")
    @PreAuthorize("@accessControl.estSoiMemeOuManagerOuRh(#employeId)")
    public SoldeCongeResponse solde(@PathVariable Long employeId,
                                    @RequestParam(defaultValue = "#{T(java.time.Year).now().getValue()}") int annee) {
        return service.solde(employeId, annee);
    }
}
