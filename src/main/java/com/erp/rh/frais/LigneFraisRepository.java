package com.erp.rh.frais;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LigneFraisRepository extends JpaRepository<LigneFrais, Long> {

    List<LigneFrais> findByNoteFraisIdOrderByDateDepenseAscIdAsc(Long noteFraisId);

    long countByNoteFraisId(Long noteFraisId);
}
