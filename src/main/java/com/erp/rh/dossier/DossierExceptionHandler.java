package com.erp.rh.dossier;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class DossierExceptionHandler {

    @ExceptionHandler(DossierException.class)
    public ResponseEntity<Map<String, String>> handle(DossierException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("erreur", e.getMessage()));
    }
    @ExceptionHandler(DossierIntrouvableException.class)
    public ResponseEntity<Map<String, String>> introuvable(DossierIntrouvableException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("erreur", e.getMessage()));
    }
}