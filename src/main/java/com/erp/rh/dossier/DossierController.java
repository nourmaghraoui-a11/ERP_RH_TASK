package com.erp.rh.dossier;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/dossiers")
public class DossierController {

    private final DossierService service;

    public DossierController(DossierService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public DossierEmploye creer(@Valid @RequestBody DossierRequest req) {
        return service.creer(req);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public List<DossierEmploye> lister() {
        return service.lister();
    }

    @GetMapping("/{id}")
    @PreAuthorize("@accessControl.peutConsulterDossier(#id)")
    public DossierEmploye trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @GetMapping("/employe/{employeId}")
    @PreAuthorize("@accessControl.estSoiMemeOuRhOuDirection(#employeId)")
    public DossierEmploye trouverParEmploye(@PathVariable Long employeId) {
        return service.trouverParEmploye(employeId);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public DossierEmploye modifier(@PathVariable Long id, @Valid @RequestBody DossierRequest req) {
        return service.modifier(id, req);
    }

    @PostMapping("/{id}/documents")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public DocumentEmploye ajouterDocument(@PathVariable Long id, @Valid @RequestBody DocumentRequest req) {
        return service.ajouterDocument(id, req);
    }

    @GetMapping("/{id}/documents")
    @PreAuthorize("@accessControl.peutConsulterDossier(#id)")
    public List<DocumentEmploye> listerDocuments(@PathVariable Long id) {
        return service.listerDocuments(id);
    }

    @DeleteMapping("/{id}/documents/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public void supprimerDocument(@PathVariable Long id, @PathVariable Long documentId) {
        service.supprimerDocument(id, documentId);
    }
}