package com.erp.rh.dossier;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DocumentEmployeRepository extends JpaRepository<DocumentEmploye, Long> {
    List<DocumentEmploye> findByDossierId(Long dossierId);
}