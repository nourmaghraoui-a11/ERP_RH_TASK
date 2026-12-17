package com.erp.rh.commun.employe;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/employes")
public class EmployeController {

    private final EmployeService service;

    public EmployeController(EmployeService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public EmployeResponse creer(@Valid @RequestBody EmployeRequest req) {
        return EmployeResponse.depuis(service.creer(req));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION', 'MANAGER', 'COMPTABILITE')")
    public List<EmployeResponse> lister(@RequestParam(required = false) String departement,
                                        @RequestParam(required = false) StatutEmploye statut) {
        return service.lister(departement, statut).stream()
                .map(EmployeResponse::depuis)
                .toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION', 'COMPTABILITE') or @accessControl.estSoiMemeOuSubordonne(#id)")
    public EmployeResponse trouver(@PathVariable Long id) {
        return EmployeResponse.depuis(service.trouver(id));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public EmployeResponse modifier(@PathVariable Long id, @Valid @RequestBody EmployeRequest req) {
        return EmployeResponse.depuis(service.modifier(id, req));
    }

    @PutMapping("/{id}/statut")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public EmployeResponse changerStatut(@PathVariable Long id, @RequestParam StatutEmploye statut) {
        return EmployeResponse.depuis(service.changerStatut(id, statut));
    }
}
