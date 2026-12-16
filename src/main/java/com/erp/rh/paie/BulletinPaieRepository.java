package com.erp.rh.paie;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BulletinPaieRepository extends JpaRepository<BulletinPaie, Long> {

    boolean existsByEmployeIdAndAnneeAndMois(Long employeId, int annee, int mois);

    List<BulletinPaie> findByEmployeIdOrderByAnneeDescMoisDesc(Long employeId);

    List<BulletinPaie> findByAnneeAndMoisOrderByEmployeId(int annee, int mois);

    List<BulletinPaie> findAllByOrderByAnneeDescMoisDescEmployeIdAsc();
}
