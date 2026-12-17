package com.erp.rh.recrutement;

import com.erp.rh.commun.security.CurrentUserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recrutement")
public class RecrutementController {

    private final RecrutementService service;
    private final CurrentUserService currentUserService;

    public RecrutementController(RecrutementService service, CurrentUserService currentUserService) {
        this.service = service;
        this.currentUserService = currentUserService;
    }

    // --- Offres d'emploi ---

    @PostMapping("/offres")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('MANAGER', 'RH', 'DIRECTION')")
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
    @PreAuthorize("hasAnyRole('MANAGER', 'RH', 'DIRECTION')")
    public OffreEmploi modifierOffre(@PathVariable Long id, @Valid @RequestBody OffreEmploiRequest req) {
        return service.modifierOffre(id, req);
    }

    @PutMapping("/offres/{id}/soumettre")
    @PreAuthorize("hasAnyRole('MANAGER', 'RH')")
    public OffreEmploi soumettreOffre(@PathVariable Long id) {
        return service.soumettreOffre(id);
    }

    @PutMapping("/offres/{id}/approuver")
    @PreAuthorize("hasRole('DIRECTION')")
    public OffreEmploi approuverOffre(@PathVariable Long id,
                                      @Valid @RequestBody(required = false) DecisionOffreRequest req) {
        return service.approuverOffre(id, req == null ? null : req.commentaire(),
                currentUserService.getCurrentEmployeId());
    }

    @PutMapping("/offres/{id}/rejeter")
    @PreAuthorize("hasRole('DIRECTION')")
    public OffreEmploi rejeterOffre(@PathVariable Long id,
                                    @Valid @RequestBody DecisionOffreRequest req) {
        return service.rejeterOffre(id, req.commentaire(), currentUserService.getCurrentEmployeId());
    }

    @PutMapping("/offres/{id}/publier")
    @PreAuthorize("hasRole('RH')")
    public OffreEmploi publierOffre(@PathVariable Long id) {
        return service.publierOffre(id);
    }

    @PutMapping("/offres/{id}/fermer")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public OffreEmploi fermerOffre(@PathVariable Long id) {
        return service.fermerOffre(id);
    }

    // --- Candidats ---

    @PostMapping("/candidats")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public Candidat creerCandidat(@Valid @RequestBody CandidatRequest req) {
        return service.creerCandidat(req);
    }

    @GetMapping("/candidats")
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public List<Candidat> listerCandidats() {
        return service.listerCandidats();
    }

    @GetMapping("/candidats/{id}")
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public Candidat trouverCandidat(@PathVariable Long id) {
        return service.trouverCandidat(id);
    }

    // --- Candidatures ---

    @PostMapping("/offres/{offreId}/candidatures")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public Candidature postuler(@PathVariable Long offreId, @Valid @RequestBody CandidatureRequest req) {
        return service.postuler(offreId, req);
    }

    @GetMapping("/offres/{offreId}/candidatures")
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public List<Candidature> listerCandidaturesOffre(@PathVariable Long offreId,
                                                     @RequestParam(required = false) StatutCandidature statut) {
        return service.listerCandidaturesOffre(offreId, statut);
    }

    @GetMapping("/candidats/{candidatId}/candidatures")
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public List<Candidature> listerCandidaturesCandidat(@PathVariable Long candidatId) {
        return service.listerCandidaturesCandidat(candidatId);
    }

    @GetMapping("/candidatures/{id}")
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public Candidature trouverCandidature(@PathVariable Long id) {
        return service.trouverCandidature(id);
    }

    @PutMapping("/candidatures/{id}/statut")
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public Candidature changerStatutCandidature(@PathVariable Long id,
                                                @RequestParam StatutCandidature statut,
                                                @RequestParam(required = false) String commentaire) {
        return service.changerStatutCandidature(id, statut, commentaire);
    }

    @PostMapping("/candidatures/{id}/embaucher")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('RH')")
    public EmbaucheResponse embaucher(@PathVariable Long id, @Valid @RequestBody EmbaucheRequest req) {
        return service.embaucher(id, req);
    }

    // --- Entretiens ---

    @PostMapping("/candidatures/{candidatureId}/entretiens")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public Entretien planifierEntretien(@PathVariable Long candidatureId, @Valid @RequestBody EntretienRequest req) {
        return service.planifierEntretien(candidatureId, req);
    }

    @GetMapping("/candidatures/{candidatureId}/entretiens")
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public List<Entretien> listerEntretiens(@PathVariable Long candidatureId) {
        return service.listerEntretiens(candidatureId);
    }

    @PutMapping("/entretiens/{id}/evaluer")
    @PreAuthorize("hasAnyRole('MANAGER', 'RH', 'DIRECTION')")
    public Entretien evaluerEntretien(@PathVariable Long id, @Valid @RequestBody EvaluationEntretienRequest req) {
        return service.evaluerEntretien(id, req);
    }

    @PutMapping("/entretiens/{id}/annuler")
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public Entretien annulerEntretien(@PathVariable Long id) {
        return service.annulerEntretien(id);
    }
}
