package com.erp.rh.simulation;

import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/simulation")
public class SimulationController {

    private final JournalEchangeService journal;
    private final GestionProjetSimulee gestionProjet;
    private final ComptabiliteSimulee comptabilite;

    public SimulationController(JournalEchangeService journal,
                                GestionProjetSimulee gestionProjet,
                                ComptabiliteSimulee comptabilite) {
        this.journal = journal;
        this.gestionProjet = gestionProjet;
        this.comptabilite = comptabilite;
    }

    /** Journal des échanges avec les modules simulés (les plus récents d'abord). */
    @GetMapping("/journal")
    @PreAuthorize("hasAnyRole('RH', 'COMPTABILITE', 'DIRECTION')")
    public List<JournalEchange> journal(@RequestParam(required = false) ModuleSimule module,
                                        @RequestParam(required = false) StatutEchange statut,
                                        @RequestParam(defaultValue = "100") int limite) {
        return journal.lister(module, statut, limite);
    }

    @GetMapping("/projets")
    public List<GestionProjetSimulee.Projet> projets() {
        return gestionProjet.lister();
    }

    @GetMapping("/budgets-formation/{annee}")
    @PreAuthorize("hasAnyRole('RH', 'COMPTABILITE', 'DIRECTION')")
    public BudgetFormation consulterBudgetFormation(@PathVariable int annee) {
        return comptabilite.consulterBudgetFormation(annee);
    }

    @PutMapping("/budgets-formation/{annee}")
    @PreAuthorize("hasAnyRole('COMPTABILITE', 'DIRECTION')")
    public BudgetFormation definirBudgetFormation(@PathVariable int annee,
                                                  @Valid @RequestBody BudgetFormationRequest req) {
        return comptabilite.definirBudgetFormation(annee, req.montantAlloue());
    }
}
