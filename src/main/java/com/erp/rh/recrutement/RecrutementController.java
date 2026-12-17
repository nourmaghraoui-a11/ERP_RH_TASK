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
    public OffreEmploiResponse creerOffre(@Valid @RequestBody OffreEmploiRequest req) {
        return OffreEmploiResponse.depuis(service.creerOffre(req));
    }

    @GetMapping("/offres")
    public List<OffreEmploiResponse> listerOffres(@RequestParam(required = false) String departement,
                                                  @RequestParam(required = false) StatutOffre statut) {
        return service.listerOffres(departement, statut).stream()
                .map(OffreEmploiResponse::depuis)
                .toList();
    }

    @GetMapping("/offres/{id}")
    public OffreEmploiResponse trouverOffre(@PathVariable Long id) {
        return OffreEmploiResponse.depuis(service.trouverOffre(id));
    }

    @PutMapping("/offres/{id}")
    @PreAuthorize("hasAnyRole('MANAGER', 'RH', 'DIRECTION')")
    public OffreEmploiResponse modifierOffre(@PathVariable Long id, @Valid @RequestBody OffreEmploiRequest req) {
        return OffreEmploiResponse.depuis(service.modifierOffre(id, req));
    }

    @PutMapping("/offres/{id}/soumettre")
    @PreAuthorize("hasAnyRole('MANAGER', 'RH')")
    public OffreEmploiResponse soumettreOffre(@PathVariable Long id) {
        return OffreEmploiResponse.depuis(service.soumettreOffre(id));
    }

    @PutMapping("/offres/{id}/approuver")
    @PreAuthorize("hasRole('DIRECTION')")
    public OffreEmploiResponse approuverOffre(@PathVariable Long id,
                                              @Valid @RequestBody(required = false) DecisionOffreRequest req) {
        return OffreEmploiResponse.depuis(service.approuverOffre(
                id, req == null ? null : req.commentaire(), currentUserService.getCurrentEmployeId()));
    }

    @PutMapping("/offres/{id}/rejeter")
    @PreAuthorize("hasRole('DIRECTION')")
    public OffreEmploiResponse rejeterOffre(@PathVariable Long id,
                                            @Valid @RequestBody DecisionOffreRequest req) {
        return OffreEmploiResponse.depuis(
                service.rejeterOffre(id, req.commentaire(), currentUserService.getCurrentEmployeId()));
    }

    @PutMapping("/offres/{id}/publier")
    @PreAuthorize("hasRole('RH')")
    public OffreEmploiResponse publierOffre(@PathVariable Long id) {
        return OffreEmploiResponse.depuis(service.publierOffre(id));
    }

    @PutMapping("/offres/{id}/fermer")
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public OffreEmploiResponse fermerOffre(@PathVariable Long id) {
        return OffreEmploiResponse.depuis(service.fermerOffre(id));
    }

    // --- Candidats ---

    @PostMapping("/candidats")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public CandidatResponse creerCandidat(@Valid @RequestBody CandidatRequest req) {
        return CandidatResponse.depuis(service.creerCandidat(req));
    }

    @GetMapping("/candidats")
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public List<CandidatResponse> listerCandidats() {
        return service.listerCandidats().stream().map(CandidatResponse::depuis).toList();
    }

    @GetMapping("/candidats/{id}")
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public CandidatResponse trouverCandidat(@PathVariable Long id) {
        return CandidatResponse.depuis(service.trouverCandidat(id));
    }

    // --- Candidatures ---

    @PostMapping("/offres/{offreId}/candidatures")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('RH', 'DIRECTION')")
    public CandidatureResponse postuler(@PathVariable Long offreId, @Valid @RequestBody CandidatureRequest req) {
        return CandidatureResponse.depuis(service.postuler(offreId, req));
    }

    @GetMapping("/offres/{offreId}/candidatures")
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public List<CandidatureResponse> listerCandidaturesOffre(@PathVariable Long offreId,
                                                             @RequestParam(required = false) StatutCandidature statut) {
        return service.listerCandidaturesOffre(offreId, statut).stream()
                .map(CandidatureResponse::depuis)
                .toList();
    }

    @GetMapping("/candidats/{candidatId}/candidatures")
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public List<CandidatureResponse> listerCandidaturesCandidat(@PathVariable Long candidatId) {
        return service.listerCandidaturesCandidat(candidatId).stream()
                .map(CandidatureResponse::depuis)
                .toList();
    }

    @GetMapping("/candidatures/{id}")
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public CandidatureResponse trouverCandidature(@PathVariable Long id) {
        return CandidatureResponse.depuis(service.trouverCandidature(id));
    }

    @PutMapping("/candidatures/{id}/statut")
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public CandidatureResponse changerStatutCandidature(@PathVariable Long id,
                                                        @RequestParam StatutCandidature statut,
                                                        @RequestParam(required = false) String commentaire) {
        return CandidatureResponse.depuis(service.changerStatutCandidature(id, statut, commentaire));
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
    public EntretienResponse planifierEntretien(@PathVariable Long candidatureId, @Valid @RequestBody EntretienRequest req) {
        return EntretienResponse.depuis(service.planifierEntretien(candidatureId, req));
    }

    @GetMapping("/candidatures/{candidatureId}/entretiens")
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public List<EntretienResponse> listerEntretiens(@PathVariable Long candidatureId) {
        return service.listerEntretiens(candidatureId).stream()
                .map(EntretienResponse::depuis)
                .toList();
    }

    @PutMapping("/entretiens/{id}/evaluer")
    @PreAuthorize("hasAnyRole('MANAGER', 'RH', 'DIRECTION')")
    public EntretienResponse evaluerEntretien(@PathVariable Long id, @Valid @RequestBody EvaluationEntretienRequest req) {
        return EntretienResponse.depuis(service.evaluerEntretien(id, req));
    }

    @PutMapping("/entretiens/{id}/annuler")
    @PreAuthorize("hasAnyRole('RH', 'MANAGER', 'DIRECTION')")
    public EntretienResponse annulerEntretien(@PathVariable Long id) {
        return EntretienResponse.depuis(service.annulerEntretien(id));
    }
}
