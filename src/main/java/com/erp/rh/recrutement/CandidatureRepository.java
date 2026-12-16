package com.erp.rh.recrutement;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CandidatureRepository extends JpaRepository<Candidature, Long> {

    boolean existsByOffreIdAndCandidatId(Long offreId, Long candidatId);

    List<Candidature> findByOffreId(Long offreId);

    List<Candidature> findByCandidatId(Long candidatId);

    List<Candidature> findByOffreIdAndStatut(Long offreId, StatutCandidature statut);

    long countByOffreIdAndStatut(Long offreId, StatutCandidature statut);
}
