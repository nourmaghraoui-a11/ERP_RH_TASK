package com.erp.rh.recrutement;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OffreEmploiRepository extends JpaRepository<OffreEmploi, Long> {

    List<OffreEmploi> findByStatut(StatutOffre statut);

    List<OffreEmploi> findByDepartement(String departement);

    List<OffreEmploi> findByDepartementAndStatut(String departement, StatutOffre statut);
}
