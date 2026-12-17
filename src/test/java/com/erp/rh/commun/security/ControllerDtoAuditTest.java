package com.erp.rh.commun.security;

import jakarta.persistence.Entity;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.core.type.filter.AnnotationTypeFilter;
import org.springframework.web.bind.annotation.RestController;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ControllerDtoAuditTest {

    @Test
    void aucunControleurNeRetourneUneEntiteJpaDirectementOuDansUnDto() throws Exception {
        ClassPathScanningCandidateComponentProvider scanner =
                new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter(new AnnotationTypeFilter(RestController.class));

        List<String> violations = new ArrayList<>();
        for (var bd : scanner.findCandidateComponents("com.erp.rh")) {
            Class<?> controllerClass = Class.forName(bd.getBeanClassName());
            for (Method method : controllerClass.getDeclaredMethods()) {
                verifierType(controllerClass.getSimpleName() + "#" + method.getName(),
                        method.getGenericReturnType(), violations);
            }
        }
        assertTrue(violations.isEmpty(), "Entités JPA exposées détectées : " + violations);
    }

    private void verifierType(String origine, Type type, List<String> violations) {
        if (type instanceof Class<?> clazz) {
            if (clazz.isAnnotationPresent(Entity.class)) {
                violations.add(origine + " -> " + clazz.getSimpleName());
            } else if (clazz.isRecord()) {
                for (RecordComponent rc : clazz.getRecordComponents()) {
                    verifierType(origine + "." + rc.getName(), rc.getGenericType(), violations);
                }
            }
        } else if (type instanceof ParameterizedType pt) {
            for (Type arg : pt.getActualTypeArguments()) {
                verifierType(origine, arg, violations);
            }
        }
    }
}
