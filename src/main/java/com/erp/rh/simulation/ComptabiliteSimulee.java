package com.erp.rh.simulation;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Faux module de comptabilité. Il reçoit les écritures générées par la paie et les
 * notes de frais, et renvoie une référence de pièce comptable.
 * Quand le vrai module existera, seule cette classe sera à remplacer.
 */
@Service
public class ComptabiliteSimulee {

    private final JournalEchangeService journal;

    public ComptabiliteSimulee(JournalEchangeService journal) {
        this.journal = journal;
    }

    public String comptabiliserPaie(Long bulletinId, Long employeId, String periode,
                                    BigDecimal salaireBrut, BigDecimal chargesPatronales, BigDecimal netAPayer) {
        String source = "BULLETIN-" + bulletinId;
        String contenu = "employe=" + employeId + "; periode=" + periode
                + "; salaire_brut=" + salaireBrut
                + "; charges_patronales=" + chargesPatronales
                + "; net_a_payer=" + netAPayer;
        return echanger("ecriture_paie", source, contenu);
    }

    public String comptabiliserNoteFrais(Long noteId, Long employeId, BigDecimal montant) {
        String source = "NOTE-FRAIS-" + noteId;
        String contenu = "employe=" + employeId + "; montant=" + montant;
        return echanger("ecriture_note_frais", source, contenu);
    }

    private String echanger(String operation, String source, String contenu) {
        String reference = "ECR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        journal.tracer(ModuleSimule.COMPTABILITE, SensEchange.ENVOI, operation, source, contenu);
        journal.tracer(ModuleSimule.COMPTABILITE, SensEchange.RECEPTION, "accuse_" + operation, reference,
                "Écriture enregistrée pour " + source);
        return reference;
    }
}
