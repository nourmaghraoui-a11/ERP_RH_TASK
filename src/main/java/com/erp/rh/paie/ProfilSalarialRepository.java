package com.erp.rh.paie;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProfilSalarialRepository extends JpaRepository<ProfilSalarial, Long> {

    Optional<ProfilSalarial> findByEmployeId(Long employeId);
}
