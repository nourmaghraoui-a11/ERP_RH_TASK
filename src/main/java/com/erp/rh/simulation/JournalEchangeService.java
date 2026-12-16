package com.erp.rh.simulation;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Journal des échanges entre le module RH et les modules simulés.
 * Les écritures se font dans une transaction indépendante (REQUIRES_NEW) :
 * un échange qui échoue reste tracé même si l'opération métier est annulée.
 */
@Service
public class JournalEchangeService {

    private static final int LONGUEUR_MAX_CONTENU = 2000;
    private static final int LONGUEUR_MAX_ERREUR = 500;

    private final JournalEchangeRepository repository;

    public JournalEchangeService(JournalEchangeRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public JournalEchange tracer(ModuleSimule module, SensEchange sens, String operation,
                                 String reference, String contenu) {
        return sauver(module, sens, operation, reference, contenu, StatutEchange.SUCCES, null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public JournalEchange tracerEchec(ModuleSimule module, SensEchange sens, String operation,
                                      String reference, String contenu, String erreur) {
        return sauver(module, sens, operation, reference, contenu, StatutEchange.ECHEC, erreur);
    }

    @Transactional(readOnly = true)
    public List<JournalEchange> lister(ModuleSimule module, StatutEchange statut, int limite) {
        PageRequest page = PageRequest.of(0, Math.max(1, Math.min(limite, 500)));
        if (module != null && statut != null) {
            return repository.findByModuleAndStatutOrderByDateEchangeDescIdDesc(module, statut, page);
        }
        if (module != null) {
            return repository.findByModuleOrderByDateEchangeDescIdDesc(module, page);
        }
        if (statut != null) {
            return repository.findByStatutOrderByDateEchangeDescIdDesc(statut, page);
        }
        return repository.findAllByOrderByDateEchangeDescIdDesc(page);
    }

    private JournalEchange sauver(ModuleSimule module, SensEchange sens, String operation, String reference,
                                  String contenu, StatutEchange statut, String erreur) {
        JournalEchange e = new JournalEchange();
        e.setModule(module);
        e.setSens(sens);
        e.setOperation(operation);
        e.setReference(reference);
        e.setContenu(tronquer(contenu, LONGUEUR_MAX_CONTENU));
        e.setStatut(statut);
        e.setMessageErreur(tronquer(erreur, LONGUEUR_MAX_ERREUR));
        return repository.save(e);
    }

    private static String tronquer(String texte, int max) {
        if (texte == null || texte.length() <= max) {
            return texte;
        }
        return texte.substring(0, max);
    }
}
