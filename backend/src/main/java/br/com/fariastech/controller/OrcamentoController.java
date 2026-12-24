package br.com.fariastech.controller;

import br.com.fariastech.entity.Orcamento;
import br.com.fariastech.repository.OrcamentoRepository;
import br.com.fariastech.service.OrcamentoService;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.data.domain.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/orcamentos")
public class OrcamentoController {
  private final OrcamentoService servico;
  private final OrcamentoRepository repo;
  OrcamentoController(OrcamentoService servico, OrcamentoRepository repo) { this.servico = servico; this.repo = repo; }

  @GetMapping Page<Orcamento> listar(@RequestParam(defaultValue = "0") int pagina) {
    return repo.findAll(PageRequest.of(pagina, 20, Sort.by("id").descending()));
  }
  @GetMapping("/{id}") Orcamento obter(@PathVariable Long id) { return servico.obter(id); }
  @PostMapping @ResponseStatus(HttpStatus.CREATED) Orcamento criar(@Valid @RequestBody OrcamentoService.Dados d) {
    return servico.salvar(null, d);
  }
  @PutMapping("/{id}") Orcamento editar(@PathVariable Long id, @Valid @RequestBody OrcamentoService.Dados d) {
    return servico.salvar(id, d);
  }
  @PostMapping("/{id}/aprovar") Map<String, String> aprovar(@PathVariable Long id) { return servico.aprovar(id); }
  @PostMapping("/{id}/recusar") void recusar(@PathVariable Long id) { servico.recusar(id); }
}
