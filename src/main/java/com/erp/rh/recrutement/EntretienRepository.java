package com.erp.rh.recrutement;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EntretienRepository extends JpaRepository<Entretien, Long> {

    List<Entretien> findByCandidatureIdOrderByDateHeureAsc(Long candidatureId);
}
