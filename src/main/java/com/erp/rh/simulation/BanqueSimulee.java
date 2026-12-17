package com.erp.rh.simulation;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

/** Fausse banque : reçoit les ordres de virement des salaires. */
@Service
public class BanqueSimulee implements BanqueClient {

    private final JournalEchangeService journal;

    public BanqueSimulee(JournalEchangeService journal) {
        this.journal = journal;
    }

    public String ordreVirement(Long employeId, String beneficiaire, BigDecimal montant, String motif) {
        String reference = "VIR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        journal.tracer(ModuleSimule.BANQUE, SensEchange.ENVOI, "ordre_virement", motif,
                "employe=" + employeId + "; beneficiaire=" + beneficiaire + "; montant=" + montant);
        journal.tracer(ModuleSimule.BANQUE, SensEchange.RECEPTION, "accuse_virement", reference,
                "Ordre de virement accepté pour " + motif);
        return reference;
    }
}
