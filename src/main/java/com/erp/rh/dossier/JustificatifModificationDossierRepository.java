package com.erp.rh.dossier;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JustificatifModificationDossierRepository extends JpaRepository<JustificatifModificationDossier, Long> {

    List<JustificatifModificationDossier> findByDemandeIdOrderByIdAsc(Long demandeId);
}
