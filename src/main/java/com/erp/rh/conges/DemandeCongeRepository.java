package com.erp.rh.conges;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface DemandeCongeRepository extends JpaRepository<DemandeConge, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT d FROM DemandeConge d WHERE d.id = :id")
    Optional<DemandeConge> findByIdForUpdate(@Param("id") Long id);

    List<DemandeConge> findByEmployeId(Long employeId);

    List<DemandeConge> findByStatut(StatutConge statut);

    List<DemandeConge> findByEmployeIdAndStatut(Long employeId, StatutConge statut);

    // Cherche les congés approuvés qui chevauchent la période demandée
    List<DemandeConge> findByEmployeIdAndStatutAndDateDebutLessThanEqualAndDateFinGreaterThanEqual(
            Long employeId, StatutConge statut, LocalDate fin, LocalDate debut);

    long countByStatut(StatutConge statut);
}
