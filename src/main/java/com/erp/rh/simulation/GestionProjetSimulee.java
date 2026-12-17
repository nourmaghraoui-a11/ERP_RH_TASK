package com.erp.rh.simulation;

import com.erp.rh.commun.exception.BusinessException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

/**
 * Faux module de gestion de projet : un petit catalogue de projets en mémoire.
 * Sert à vérifier le code projet d'une ligne de note de frais et à y imputer les coûts.
 */
@Service
public class GestionProjetSimulee {

    public record Projet(String code, String nom, boolean actif) {}

    private static final List<Projet> PROJETS = List.of(
            new Projet("PRJ-001", "Refonte du site web", true),
            new Projet("PRJ-002", "Migration de l'ERP", true),
            new Projet("PRJ-003", "Audit de sécurité", true),
            new Projet("PRJ-004", "Salon professionnel 2024", false)
    );

    private final JournalEchangeService journal;

    public GestionProjetSimulee(JournalEchangeService journal) {
        this.journal = journal;
    }

    public List<Projet> lister() {
        return PROJETS;
    }

    /** Lève une BusinessException si le projet n'existe pas ou n'est plus actif. */
    public Projet verifierProjetActif(String code) {
        journal.tracer(ModuleSimule.GESTION_PROJET, SensEchange.ENVOI, "verifier_projet", code, "code=" + code);
        Projet projet = PROJETS.stream().filter(p -> p.code().equalsIgnoreCase(code)).findFirst().orElse(null);
        if (projet == null) {
            String message = "Projet inconnu : " + code;
            journal.tracerEchec(ModuleSimule.GESTION_PROJET, SensEchange.RECEPTION, "reponse_projet", code,
                    "code=" + code, message);
            throw new BusinessException(message);
        }
        if (!projet.actif()) {
            String message = "Le projet " + code + " est clôturé : on ne peut plus lui imputer de frais.";
            journal.tracerEchec(ModuleSimule.GESTION_PROJET, SensEchange.RECEPTION, "reponse_projet", code,
                    "code=" + code, message);
            throw new BusinessException(message);
        }
        journal.tracer(ModuleSimule.GESTION_PROJET, SensEchange.RECEPTION, "reponse_projet", code,
                "projet actif : " + projet.nom());
        return projet;
    }

    public void imputerFrais(String codeProjet, Long noteFraisId, BigDecimal montant) {
        journal.tracer(ModuleSimule.GESTION_PROJET, SensEchange.ENVOI, "imputer_frais", codeProjet,
                "note_frais=" + noteFraisId + "; montant=" + montant);
        journal.tracer(ModuleSimule.GESTION_PROJET, SensEchange.RECEPTION, "accuse_imputation", codeProjet,
                "Coût imputé au projet " + codeProjet);
    }
}
