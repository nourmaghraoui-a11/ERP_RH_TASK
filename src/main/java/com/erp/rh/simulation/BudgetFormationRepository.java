package com.erp.rh.simulation;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface BudgetFormationRepository extends JpaRepository<BudgetFormation, Integer> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM BudgetFormation b WHERE b.annee = :annee")
    Optional<BudgetFormation> findByAnneeForUpdate(@Param("annee") Integer annee);
}
