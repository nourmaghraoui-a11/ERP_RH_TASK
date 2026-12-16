package com.erp.rh.integration;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TacheIntegrationRepository extends JpaRepository<TacheIntegration, Long> {

    List<TacheIntegration> findByParcoursIdOrderByDateEcheanceAscIdAsc(Long parcoursId);

    long countByParcoursIdAndObligatoireTrueAndStatutNot(Long parcoursId, StatutTache statut);
}
