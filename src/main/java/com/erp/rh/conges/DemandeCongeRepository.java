package com.erp.rh.conges;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface DemandeCongeRepository extends JpaRepository<DemandeConge, Long> {

    List<DemandeConge> findByEmployeId(Long employeId);

    List<DemandeConge> findByStatut(StatutConge statut);

    List<DemandeConge> findByEmployeIdAndStatut(Long employeId, StatutConge statut);

    // Cherche les congés approuvés qui chevauchent la période demandée
    List<DemandeConge> findByEmployeIdAndStatutAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
            Long employeId, StatutConge statut, LocalDate fin, LocalDate debut);
    long countByStatut(StatutConge statut);
}