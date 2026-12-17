package com.erp.rh.frais;

import java.util.List;

public record NoteFraisResponse(
        NoteFraisResumeResponse note,
        List<LigneFraisResponse> lignes
) {
    public static NoteFraisResponse depuis(NoteFrais note, List<LigneFrais> lignes) {
        return new NoteFraisResponse(
                NoteFraisResumeResponse.depuis(note),
                lignes.stream().map(LigneFraisResponse::depuis).toList()
        );
    }
}
