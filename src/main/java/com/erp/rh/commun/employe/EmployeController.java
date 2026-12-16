package com.erp.rh.commun.employe;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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
    public Employe creer(@Valid @RequestBody EmployeRequest req) {
        return service.creer(req);
    }

    @GetMapping
    public List<Employe> lister(@RequestParam(required = false) String departement,
                                @RequestParam(required = false) StatutEmploye statut) {
        return service.lister(departement, statut);
    }

    @GetMapping("/{id}")
    public Employe trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @PutMapping("/{id}")
    public Employe modifier(@PathVariable Long id, @Valid @RequestBody EmployeRequest req) {
        return service.modifier(id, req);
    }

    @PutMapping("/{id}/statut")
    public Employe changerStatut(@PathVariable Long id, @RequestParam StatutEmploye statut) {
        return service.changerStatut(id, statut);
    }
}
