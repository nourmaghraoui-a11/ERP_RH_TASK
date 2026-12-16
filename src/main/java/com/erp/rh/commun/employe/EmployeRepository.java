package com.erp.rh.commun.employe;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EmployeRepository extends JpaRepository<Employe, Long> {

    Optional<Employe> findByEmail(String email);

    Optional<Employe> findByMatricule(String matricule);

    boolean existsByEmail(String email);

    boolean existsByMatricule(String matricule);

    List<Employe> findByDepartement(String departement);

    List<Employe> findByStatut(StatutEmploye statut);

    List<Employe> findByDepartementAndStatut(String departement, StatutEmploye statut);
}
