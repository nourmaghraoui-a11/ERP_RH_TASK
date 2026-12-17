package com.erp.rh.dossier;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface DemandeModificationDossierRepository extends JpaRepository<DemandeModificationDossier, Long> {

    boolean existsByDossierIdAndStatutIn(Long dossierId, Collection<StatutModificationDossier> statuts);

    List<DemandeModificationDossier> findByDossierIdOrderByDateCreationDescIdDesc(Long dossierId);

    List<DemandeModificationDossier> findByEmployeIdOrderByDateCreationDescIdDesc(Long employeId);

    List<DemandeModificationDossier> findByStatutOrderByDateCreationDescIdDesc(StatutModificationDossier statut);

    List<DemandeModificationDossier> findByEmployeIdAndStatutOrderByDateCreationDescIdDesc(
            Long employeId, StatutModificationDossier statut);

    List<DemandeModificationDossier> findAllByOrderByDateCreationDescIdDesc();
}
