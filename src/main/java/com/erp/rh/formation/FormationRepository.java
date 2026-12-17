package com.erp.rh.formation;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface FormationRepository extends JpaRepository<Formation, Long> {

    List<Formation> findByActifTrue();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Formation f WHERE f.id = :id")
    Optional<Formation> findByIdForUpdate(@Param("id") Long id);
}
