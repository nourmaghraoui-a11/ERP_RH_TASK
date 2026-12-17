package com.erp.rh.frais;

import java.util.List;

public record NoteFraisResponse(NoteFrais note, List<LigneFrais> lignes) {}
