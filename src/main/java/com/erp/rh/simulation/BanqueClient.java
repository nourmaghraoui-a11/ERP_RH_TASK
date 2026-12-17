package com.erp.rh.simulation;

import java.math.BigDecimal;

public interface BanqueClient {

    String ordreVirement(Long employeId, String beneficiaire, BigDecimal montant, String motif);
}
