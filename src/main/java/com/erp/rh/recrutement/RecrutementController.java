package com.erp.rh.recrutement;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recrutement")
public class RecrutementController {

    private final RecrutementService service;

    public RecrutementController(RecrutementService service) {
        this.service = service;
    }

    // --- Offres d'emploi ---

    @PostMapping("/offres")
    @ResponseStatus(HttpStatus.CREATED)
    public OffreEmploi creerOffre(@Valid @RequestBody OffreEmploiRequest req) {
        return service.creerOffre(req);
    }

    @GetMapping("/offres")
    public List<OffreEmploi> listerOffres(@RequestParam(required = false) String departement,
                                          @RequestParam(required = false) StatutOffre statut) {
        return service.listerOffres(departement, statut);
    }

    @GetMapping("/offres/{id}")
    public OffreEmploi trouverOffre(@PathVariable Long id) {
        return service.trouverOffre(id);
    }

    @PutMapping("/offres/{id}")
    public OffreEmploi modifierOffre(@PathVariable Long id, @Valid @RequestBody OffreEmploiRequest req) {
        return service.modifierOffre(id, req);
    }

    @PutMapping("/offres/{id}/publier")
    public OffreEmploi publierOffre(@PathVariable Long id) {
        return service.publierOffre(id);
    }

    @PutMapping("/offres/{id}/fermer")
    public OffreEmploi fermerOffre(@PathVariable Long id) {
        return service.fermerOffre(id);
    }

    // --- Candidats ---

    @PostMapping("/candidats")
    @ResponseStatus(HttpStatus.CREATED)
    public Candidat creerCandidat(@Valid @RequestBody CandidatRequest req) {
        return service.creerCandidat(req);
    }

    @GetMapping("/candidats")
    public List<Candidat> listerCandidats() {
        return service.listerCandidats();
    }

    @GetMapping("/candidats/{id}")
    public Candidat trouverCandidat(@PathVariable Long id) {
        return service.trouverCandidat(id);
    }

    // --- Candidatures ---

    @PostMapping("/offres/{offreId}/candidatures")
    @ResponseStatus(HttpStatus.CREATED)
    public Candidature postuler(@PathVariable Long offreId, @Valid @RequestBody CandidatureRequest req) {
        return service.postuler(offreId, req);
    }

    @GetMapping("/offres/{offreId}/candidatures")
    public List<Candidature> listerCandidaturesOffre(@PathVariable Long offreId,
                                                     @RequestParam(required = false) StatutCandidature statut) {
        return service.listerCandidaturesOffre(offreId, statut);
    }

    @GetMapping("/candidats/{candidatId}/candidatures")
    public List<Candidature> listerCandidaturesCandidat(@PathVariable Long candidatId) {
        return service.listerCandidaturesCandidat(candidatId);
    }

    @GetMapping("/candidatures/{id}")
    public Candidature trouverCandidature(@PathVariable Long id) {
        return service.trouverCandidature(id);
    }

    @PutMapping("/candidatures/{id}/statut")
    public Candidature changerStatutCandidature(@PathVariable Long id,
                                                @RequestParam StatutCandidature statut,
                                                @RequestParam(required = false) String commentaire) {
        return service.changerStatutCandidature(id, statut, commentaire);
    }

    @PostMapping("/candidatures/{id}/embaucher")
    @ResponseStatus(HttpStatus.CREATED)
    public EmbaucheResponse embaucher(@PathVariable Long id, @Valid @RequestBody EmbaucheRequest req) {
        return service.embaucher(id, req);
    }

    // --- Entretiens ---

    @PostMapping("/candidatures/{candidatureId}/entretiens")
    @ResponseStatus(HttpStatus.CREATED)
    public Entretien planifierEntretien(@PathVariable Long candidatureId, @Valid @RequestBody EntretienRequest req) {
        return service.planifierEntretien(candidatureId, req);
    }

    @GetMapping("/candidatures/{candidatureId}/entretiens")
    public List<Entretien> listerEntretiens(@PathVariable Long candidatureId) {
        return service.listerEntretiens(candidatureId);
    }

    @PutMapping("/entretiens/{id}/evaluer")
    public Entretien evaluerEntretien(@PathVariable Long id, @Valid @RequestBody EvaluationEntretienRequest req) {
        return service.evaluerEntretien(id, req);
    }

    @PutMapping("/entretiens/{id}/annuler")
    public Entretien annulerEntretien(@PathVariable Long id) {
        return service.annulerEntretien(id);
    }
}
