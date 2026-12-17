package com.erp.rh.formation;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface InscriptionFormationRepository extends JpaRepository<InscriptionFormation, Long> {
    List<InscriptionFormation> findByFormationId(Long formationId);
    List<InscriptionFormation> findByEmployeId(Long employeId);
    boolean existsByFormationIdAndEmployeId(Long formationId, Long employeId);
    boolean existsByFormationIdAndEmployeIdAndStatutIn(Long formationId, Long employeId, Collection<StatutInscription> statuts);
    boolean existsByFormationId(Long formationId);
    long countByFormationIdAndStatutIn(Long formationId, Collection<StatutInscription> statuts);
    long countByFormationIdAndStatutNot(Long formationId, StatutInscription statut);
    long countByStatut(StatutInscription statut);
}
