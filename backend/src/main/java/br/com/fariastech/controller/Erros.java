package br.com.fariastech.controller;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestControllerAdvice
public class Erros {
  @ExceptionHandler(IllegalArgumentException.class) @ResponseStatus(HttpStatus.BAD_REQUEST)
  Map<String, String> invalido(IllegalArgumentException e) { return Map.of("erro", e.getMessage()); }
  @ExceptionHandler(DataIntegrityViolationException.class) @ResponseStatus(HttpStatus.CONFLICT)
  Map<String, String> conflito() { return Map.of("erro", "Dados incompletos, duplicados ou inválidos"); }
}
