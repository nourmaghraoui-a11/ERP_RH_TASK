package com.erp.rh.commun.employe;

import com.erp.rh.commun.exception.BusinessException;
import com.erp.rh.commun.exception.ConflictException;
import com.erp.rh.commun.exception.ResourceNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class EmployeService {

    private final EmployeRepository repository;
    private final PasswordEncoder passwordEncoder;

    public EmployeService(EmployeRepository repository, PasswordEncoder passwordEncoder) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    public Employe creer(EmployeRequest req) {
        String email = req.email().trim().toLowerCase();
        if (repository.existsByEmail(email)) {
            throw new ConflictException("Un employé existe déjà avec l'email : " + email);
        }
        String matricule = resolverMatricule(req.matricule());
        if (repository.existsByMatricule(matricule)) {
            throw new ConflictException("Un employé existe déjà avec le matricule : " + matricule);
        }
        verifierManager(req.managerId(), null);

        Employe employe = new Employe();
        employe.setMatricule(matricule);
        appliquer(employe, req);
        return repository.save(employe);
    }

    @Transactional(readOnly = true)
    public List<Employe> lister(String departement, StatutEmploye statut) {
        if (departement != null && statut != null) {
            return repository.findByDepartementAndStatut(departement, statut);
        }
        if (departement != null) {
            return repository.findByDepartement(departement);
        }
        if (statut != null) {
            return repository.findByStatut(statut);
        }
        return repository.findAll();
    }

    @Transactional(readOnly = true)
    public Employe trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employé introuvable : " + id));
    }

    public Employe modifier(Long id, EmployeRequest req) {
        Employe employe = trouver(id);
        String email = req.email().trim().toLowerCase();
        if (!employe.getEmail().equalsIgnoreCase(email) && repository.existsByEmail(email)) {
            throw new ConflictException("Un employé existe déjà avec l'email : " + email);
        }
        if (req.matricule() != null && !req.matricule().isBlank()
                && !employe.getMatricule().equals(req.matricule())
                && repository.existsByMatricule(req.matricule())) {
            throw new ConflictException("Un employé existe déjà avec le matricule : " + req.matricule());
        }
        verifierManager(req.managerId(), id);

        if (req.matricule() != null && !req.matricule().isBlank()) {
            employe.setMatricule(req.matricule().trim());
        }
        appliquer(employe, req);
        return employe;
    }

    public Employe changerStatut(Long id, StatutEmploye statut) {
        if (statut == null) {
            throw new BusinessException("Le statut est obligatoire.");
        }
        Employe employe = trouver(id);
        employe.setStatut(statut);
        return employe;
    }

    private void verifierManager(Long managerId, Long employeId) {
        if (managerId == null) {
            return;
        }
        if (employeId != null && managerId.equals(employeId)) {
            throw new BusinessException("Un employé ne peut pas être son propre manager.");
        }
        if (!repository.existsById(managerId)) {
            throw new ResourceNotFoundException("Manager introuvable : " + managerId);
        }
    }

    private String resolverMatricule(String matricule) {
        if (matricule != null && !matricule.isBlank()) {
            return matricule.trim();
        }
        return "EMP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    private void appliquer(Employe e, EmployeRequest r) {
        e.setNom(r.nom().trim());
        e.setPrenom(r.prenom().trim());
        e.setEmail(r.email().trim().toLowerCase());
        e.setTelephone(r.telephone());
        e.setPoste(r.poste().trim());
        e.setDepartement(r.departement().trim());
        e.setDateEmbauche(r.dateEmbauche());
        e.setManagerId(r.managerId());
        if (r.role() != null) {
            e.setRole(r.role());
        }
        if (r.statut() != null) {
            e.setStatut(r.statut());
        }
        if (r.motDePasse() != null && !r.motDePasse().isBlank()) {
            e.setMotDePasseHash(passwordEncoder.encode(r.motDePasse()));
        }
    }
}
