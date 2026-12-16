package com.erp.rh.conges;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;
import java.time.temporal.ChronoUnit;

@RestControllerAdvice
public class CongeExceptionHandler {

    @ExceptionHandler(CongeException.class)
    public ResponseEntity<Map<String, String>> handle(CongeException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("erreur", e.getMessage()));

    }
    @ExceptionHandler(CongeIntrouvableException.class)
    public ResponseEntity<Map<String, String>> introuvable(CongeIntrouvableException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("erreur", e.getMessage()));
    }


}
