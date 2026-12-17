package com.erp.rh.formation;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class FormationExceptionHandler {

    @ExceptionHandler(FormationException.class)
    public ResponseEntity<Map<String, String>> handle(FormationException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("erreur", e.getMessage()));
    }
    @ExceptionHandler(FormationIntrouvableException.class)
    public ResponseEntity<Map<String, String>> introuvable(FormationIntrouvableException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("erreur", e.getMessage()));
    }
}