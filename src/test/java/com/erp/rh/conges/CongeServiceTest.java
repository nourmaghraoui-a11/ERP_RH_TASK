package com.erp.rh.conges;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CongeServiceTest {

    @Mock
    private DemandeCongeRepository repository;

    @InjectMocks
    private CongeService service;

    @Test
    void lister_avecEmployeIdEtStatut_utiliseFiltreCombine() {
        DemandeConge d = new DemandeConge();
        when(repository.findByEmployeIdAndStatut(1L, StatutConge.APPROUVE)).thenReturn(List.of(d));

        List<DemandeConge> result = service.lister(1L, StatutConge.APPROUVE);

        assertEquals(1, result.size());
        verify(repository).findByEmployeIdAndStatut(1L, StatutConge.APPROUVE);
    }
}
