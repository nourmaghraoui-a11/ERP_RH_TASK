package com.erp.rh.simulation;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JournalEchangeRepository extends JpaRepository<JournalEchange, Long> {

    List<JournalEchange> findAllByOrderByDateEchangeDescIdDesc(Pageable pageable);

    List<JournalEchange> findByModuleOrderByDateEchangeDescIdDesc(ModuleSimule module, Pageable pageable);

    List<JournalEchange> findByStatutOrderByDateEchangeDescIdDesc(StatutEchange statut, Pageable pageable);

    List<JournalEchange> findByModuleAndStatutOrderByDateEchangeDescIdDesc(
            ModuleSimule module, StatutEchange statut, Pageable pageable);
}
