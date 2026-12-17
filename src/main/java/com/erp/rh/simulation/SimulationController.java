package com.erp.rh.simulation;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/simulation")
public class SimulationController {

    private final JournalEchangeService journal;
    private final GestionProjetSimulee gestionProjet;

    public SimulationController(JournalEchangeService journal, GestionProjetSimulee gestionProjet) {
        this.journal = journal;
        this.gestionProjet = gestionProjet;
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
}
