package br.com.fariastech.controller;

import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.web.bind.annotation.*;

@RestController
public class OsController {
  private final JdbcClient jdbc;

  OsController(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @GetMapping("/api/orcamentos/{id}/os")
  Map<String, Object> os(@PathVariable Long id) {
    return jdbc.sql(
        "select numero, cast(data_entrada as varchar) as entrada, acessorios, estado_fisico from ordens_servico where orcamento_id = ?")
        .param(id).query().listOfRows().stream().findFirst().orElse(Map.of());
  }
}
