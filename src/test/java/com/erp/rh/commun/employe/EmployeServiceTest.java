package com.erp.rh.commun.employe;

import com.erp.rh.commun.exception.BusinessException;
import com.erp.rh.commun.exception.ConflictException;
import com.erp.rh.commun.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeServiceTest {

    @Mock
    private EmployeRepository repository;

    @InjectMocks
    private EmployeService service;

    @Test
    void creer_genereMatriculeEtNormaliseEmail() {
        EmployeRequest req = new EmployeRequest(
                null, "Dupont", "Jean", "Jean.Dupont@Erp.Com",
                "0600000000", "Développeur", "IT", LocalDate.of(2026, 12, 16),
                null, null, null
        );
        when(repository.existsByEmail("jean.dupont@erp.com")).thenReturn(false);
        when(repository.existsByMatricule(any())).thenReturn(false);
        when(repository.save(any(Employe.class))).thenAnswer(inv -> inv.getArgument(0));

        Employe saved = service.creer(req);

        assertEquals("jean.dupont@erp.com", saved.getEmail());
        assertNotNull(saved.getMatricule());
        assertTrue(saved.getMatricule().startsWith("EMP-"));
        assertEquals(RoleEmploye.EMPLOYE, saved.getRole());
        assertEquals(StatutEmploye.ACTIF, saved.getStatut());
    }

    @Test
    void creer_emailExistant_leveConflictException() {
        EmployeRequest req = new EmployeRequest(
                "EMP-001", "Dupont", "Jean", "jean@erp.com",
                null, "Dev", "IT", LocalDate.now(), null, null, null
        );
        when(repository.existsByEmail("jean@erp.com")).thenReturn(true);

        assertThrows(ConflictException.class, () -> service.creer(req));
        verify(repository, never()).save(any());
    }

    @Test
    void modifier_autoManager_leveBusinessException() {
        Employe existing = new Employe();
        existing.setEmail("jean@erp.com");
        existing.setMatricule("EMP-001");
        when(repository.findById(1L)).thenReturn(Optional.of(existing));

        EmployeRequest req = new EmployeRequest(
                "EMP-001", "Dupont", "Jean", "jean@erp.com",
                null, "Dev", "IT", LocalDate.now(), 1L, null, null
        );

        assertThrows(BusinessException.class, () -> service.modifier(1L, req));
    }

    @Test
    void trouver_absent_leveResourceNotFoundException() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.trouver(99L));
    }
}
