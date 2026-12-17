package com.erp.rh.simulation;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/simulation")
public class SimulationController {

    private final JournalEchangeService journal;
    private final GestionProjetClient gestionProjet;
    private final ComptabiliteClient comptabilite;

    public SimulationController(JournalEchangeService journal,
                                GestionProjetClient gestionProjet,
                                ComptabiliteClient comptabilite) {
        this.journal = journal;
        this.gestionProjet = gestionProjet;
        this.comptabilite = comptabilite;
    }

    /** Journal des échanges avec les modules simulés (les plus récents d'abord). */
    @GetMapping("/journal")
    @PreAuthorize("hasAnyRole('RH', 'COMPTABILITE', 'DIRECTION')")
    public List<JournalEchangeResponse> journal(@RequestParam(required = false) ModuleSimule module,
                                                @RequestParam(required = false) StatutEchange statut,
                                                @RequestParam(defaultValue = "100") int limite) {
        return journal.lister(module, statut, limite).stream()
                .map(JournalEchangeResponse::depuis)
                .toList();
    }

    @GetMapping("/projets")
    public List<GestionProjetClient.Projet> projets() {
        return gestionProjet.lister();
    }

    @GetMapping("/budgets-formation/{annee}")
    @PreAuthorize("hasAnyRole('RH', 'COMPTABILITE', 'DIRECTION')")
    public BudgetFormationResponse consulterBudgetFormation(@PathVariable int annee) {
        return BudgetFormationResponse.depuis(comptabilite.consulterBudgetFormation(annee));
    }

    @PutMapping("/budgets-formation/{annee}")
    @PreAuthorize("hasAnyRole('COMPTABILITE', 'DIRECTION')")
    public BudgetFormationResponse definirBudgetFormation(@PathVariable int annee,
                                                          @Valid @RequestBody BudgetFormationRequest req) {
        return BudgetFormationResponse.depuis(comptabilite.definirBudgetFormation(annee, req.montantAlloue()));
    }
}
