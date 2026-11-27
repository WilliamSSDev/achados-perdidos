package com.academic.lostandfound.presentation.controller;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.security.authentication.BadCredentialsException;
@RestControllerAdvice
public class ApiErrors {
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<?> status(ResponseStatusException e) { return ResponseEntity.status(e.getStatusCode()).body(Map.of("message", e.getReason() == null ? "Não foi possível concluir a operação." : e.getReason())); }
    @ExceptionHandler({IllegalArgumentException.class, MethodArgumentNotValidException.class})
    public ResponseEntity<?> invalid(Exception e) { return ResponseEntity.badRequest().body(Map.of("message", e instanceof IllegalArgumentException ? e.getMessage() : "Confira os campos obrigatórios e seus formatos.")); }
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<?> conflict(Exception e) { return ResponseEntity.status(409).body(Map.of("message", "Os dados já estão cadastrados ou são incompatíveis com o registro.")); }
    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<?> credentials(Exception e) { return ResponseEntity.status(401).body(Map.of("message", "E-mail ou senha inválidos.")); }
}
