package com.erp.rh.dossier;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface DossierEmployeRepository extends JpaRepository<DossierEmploye, Long> {
    Optional<DossierEmploye> findByEmployeId(Long employeId);
    boolean existsByEmployeId(Long employeId);
}