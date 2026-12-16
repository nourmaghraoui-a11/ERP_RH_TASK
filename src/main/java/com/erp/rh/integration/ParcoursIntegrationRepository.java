package com.erp.rh.integration;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ParcoursIntegrationRepository extends JpaRepository<ParcoursIntegration, Long> {

    Optional<ParcoursIntegration> findByEmployeId(Long employeId);

    boolean existsByEmployeId(Long employeId);

    List<ParcoursIntegration> findByStatut(StatutIntegration statut);
}
