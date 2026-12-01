
package com.academic.lostandfound.presentation.controller;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.security.authentication.BadCredentialsException;

@RestControllerAdvice
public class ApiErrors {

    // Erros HTTP personalizados
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<?> status(ResponseStatusException e) {

        String message = e.getReason() != null
            ? e.getReason()
            : "Não foi possível concluir a operação.";

        return ResponseEntity.status(e.getStatusCode())
            .body(Map.of("message", message));
    }

    // Erros de validação
    @ExceptionHandler({
        IllegalArgumentException.class,
        MethodArgumentNotValidException.class
    })
    public ResponseEntity<?> invalid(Exception e) {

        String message = e instanceof IllegalArgumentException
            ? e.getMessage()
            : "Confira os campos obrigatórios e seus formatos.";

        return ResponseEntity.badRequest()
            .body(Map.of("message", message));
    }

    // Conflitos com os dados do banco
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<?> conflict(Exception e) {

        return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(Map.of(
                "message",
                "Os dados já estão cadastrados ou são incompatíveis com o registro."
            ));
    }

    // Erros de autenticação
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<?> credentials(Exception e) {

        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body(Map.of("message", "E-mail ou senha inválidos."));
    }
}
