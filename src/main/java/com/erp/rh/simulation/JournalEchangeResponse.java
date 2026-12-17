package com.erp.rh.simulation;

import java.time.LocalDateTime;

public record JournalEchangeResponse(
        Long id,
        ModuleSimule module,
        SensEchange sens,
        String operation,
        String reference,
        String contenu,
        StatutEchange statut,
        String messageErreur,
        LocalDateTime dateEchange
) {
    public static JournalEchangeResponse depuis(JournalEchange j) {
        return new JournalEchangeResponse(
                j.getId(),
                j.getModule(),
                j.getSens(),
                j.getOperation(),
                j.getReference(),
                j.getContenu(),
                j.getStatut(),
                j.getMessageErreur(),
                j.getDateEchange()
        );
    }
}
