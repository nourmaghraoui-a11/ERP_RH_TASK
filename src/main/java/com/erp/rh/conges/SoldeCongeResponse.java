package com.erp.rh.conges;

public record SoldeCongeResponse(
        Long employeId,
        int annee,
        int joursAcquis,
        long joursPris,
        long joursRestants
) {}