package com.erp.rh.frais;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NoteFraisRepository extends JpaRepository<NoteFrais, Long> {

    List<NoteFrais> findByEmployeIdOrderByDateCreationDescIdDesc(Long employeId);

    List<NoteFrais> findByStatutOrderByDateCreationDescIdDesc(StatutNoteFrais statut);

    List<NoteFrais> findByEmployeIdAndStatutOrderByDateCreationDescIdDesc(Long employeId, StatutNoteFrais statut);

    List<NoteFrais> findAllByOrderByDateCreationDescIdDesc();

    /** Notes validées par la comptabilité, pas encore réservées par un bulletin de paie. */
    List<NoteFrais> findByEmployeIdAndStatutAndBulletinPaieIdIsNull(Long employeId, StatutNoteFrais statut);

    List<NoteFrais> findByBulletinPaieId(Long bulletinPaieId);
}
