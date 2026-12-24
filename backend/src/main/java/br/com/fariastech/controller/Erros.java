package br.com.fariastech.controller;

import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class Erros {
  private static final Logger log = LoggerFactory.getLogger(Erros.class);

  @ExceptionHandler(IllegalArgumentException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  Map<String, String> invalido(IllegalArgumentException e) {
    return Map.of("erro", e.getMessage() != null ? e.getMessage() : "Dados inválidos");
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  Map<String, String> validacao(MethodArgumentNotValidException e) {
    String msg = e.getBindingResult().getFieldErrors().stream()
        .map(FieldError::getDefaultMessage)
        .filter(m -> m != null && !m.isBlank())
        .distinct()
        .collect(Collectors.joining("; "));
    return Map.of("erro", msg.isBlank() ? "Campos obrigatórios ausentes ou inválidos" : msg);
  }

  @ExceptionHandler({
      HttpMessageNotReadableException.class,
      MethodArgumentTypeMismatchException.class,
      MissingServletRequestParameterException.class
  })
  @ResponseStatus(HttpStatus.BAD_REQUEST)
  Map<String, String> requisicaoInvalida() {
    return Map.of("erro", "Dados da requisição inválidos ou malformados");
  }

  @ExceptionHandler(ResponseStatusException.class)
  ResponseEntity<Map<String, String>> status(ResponseStatusException e) {
    String msg = e.getReason() != null && !e.getReason().isBlank()
        ? e.getReason()
        : "Não foi possível processar a requisição";
    return ResponseEntity.status(e.getStatusCode()).body(Map.of("erro", msg));
  }

  @ExceptionHandler(DataIntegrityViolationException.class)
  ResponseEntity<Map<String, String>> conflito(DataIntegrityViolationException e) {
    String detalhe = e.getMostSpecificCause() != null && e.getMostSpecificCause().getMessage() != null
        ? e.getMostSpecificCause().getMessage().toLowerCase(Locale.ROOT)
        : "";
    if (detalhe.contains("cpf")) {
      return ResponseEntity.status(HttpStatus.CONFLICT)
          .body(Map.of("erro", "Já existe um cliente cadastrado com este CPF"));
    }
    if (detalhe.contains("email")) {
      return ResponseEntity.status(HttpStatus.CONFLICT)
          .body(Map.of("erro", "Já existe um usuário cadastrado com este e-mail"));
    }
    if (detalhe.contains("numero")) {
      return ResponseEntity.status(HttpStatus.CONFLICT)
          .body(Map.of("erro", "Já existe um registro com este número"));
    }
    if (detalhe.contains("not-null") || detalhe.contains("null value in column")) {
      return ResponseEntity.badRequest()
          .body(Map.of("erro", "Campos obrigatórios não preenchidos"));
    }
    if (detalhe.contains("foreign key")) {
      return ResponseEntity.badRequest()
          .body(Map.of("erro", "Registro associado não encontrado"));
    }
    if (detalhe.contains("value too long")) {
      return ResponseEntity.badRequest()
          .body(Map.of("erro", "Um ou mais campos excedem o tamanho máximo permitido"));
    }
    return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(Map.of("erro", "Dados incompletos, duplicados ou inválidos"));
  }

  @ExceptionHandler(Exception.class)
  @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
  Map<String, String> inesperado(Exception e) {
    log.error("Erro interno não tratado", e);
    return Map.of("erro", "Erro interno inesperado. Tente novamente.");
  }
}
