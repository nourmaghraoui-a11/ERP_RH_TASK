package com.erp.rh.dossier;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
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
    public DossierEmploye creer(@Valid @RequestBody DossierRequest req) {
        return service.creer(req);
    }

    @GetMapping
    public List<DossierEmploye> lister() {
        return service.lister();
    }

    @GetMapping("/{id}")
    public DossierEmploye trouver(@PathVariable Long id) {
        return service.trouver(id);
    }

    @GetMapping("/employe/{employeId}")
    public DossierEmploye trouverParEmploye(@PathVariable Long employeId) {
        return service.trouverParEmploye(employeId);
    }

    @PutMapping("/{id}")
    public DossierEmploye modifier(@PathVariable Long id, @Valid @RequestBody DossierRequest req) {
        return service.modifier(id, req);
    }

    @PostMapping("/{id}/documents")
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentEmploye ajouterDocument(@PathVariable Long id, @Valid @RequestBody DocumentRequest req) {
        return service.ajouterDocument(id, req);
    }

    @GetMapping("/{id}/documents")
    public List<DocumentEmploye> listerDocuments(@PathVariable Long id) {
        return service.listerDocuments(id);
    }

    @DeleteMapping("/{id}/documents/{documentId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimerDocument(@PathVariable Long id, @PathVariable Long documentId) {
        service.supprimerDocument(id, documentId);
    }
}