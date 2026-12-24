package br.com.fariastech.controller;

import br.com.fariastech.entity.Cliente;
import br.com.fariastech.repository.ClienteRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.Instant;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController @RequestMapping("/api/clientes")
public class ClienteController {
  record Dados(@NotBlank String nome, @NotBlank String telefone, String whatsapp, String cpf, String endereco,
      String bairro, String cidade, @Size(min = 2, max = 2) String estado, String cep, String observacoes) {}
  record Resposta(Long id, String nome, String telefone, String whatsapp, String cpf, String endereco,
      String bairro, String cidade, String estado, String cep, String observacoes, Instant criadoEm) {
    static Resposta de(Cliente c) {
      return new Resposta(c.id, c.nome, c.telefone, c.whatsapp, c.cpf, c.endereco, c.bairro, c.cidade,
          c.estado, c.cep, c.observacoes, c.criadoEm);
    }
  }
  private final ClienteRepository repo;
  ClienteController(ClienteRepository repo) { this.repo = repo; }

  @GetMapping Page<Resposta> listar(@RequestParam(defaultValue = "") String busca,
      @RequestParam(defaultValue = "0") int pagina) {
    return repo.buscar(busca, PageRequest.of(pagina, 20, Sort.by("nome"))).map(Resposta::de);
  }
  @GetMapping("/{id}") Resposta obter(@PathVariable Long id) { return Resposta.de(achar(id)); }

  @PostMapping @ResponseStatus(HttpStatus.CREATED) Resposta criar(@Valid @RequestBody Dados d) {
    return salvar(new Cliente(), d);
  }
  @PutMapping("/{id}") Resposta editar(@PathVariable Long id, @Valid @RequestBody Dados d) {
    return salvar(achar(id), d);
  }
  @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) void arquivar(@PathVariable Long id) {
    var c = achar(id);
    c.arquivadoEm = Instant.now();
    repo.save(c);
  }

  private Cliente achar(Long id) {
    return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
  }
  private Resposta salvar(Cliente c, Dados d) {
    c.nome = d.nome().trim(); c.telefone = digitos(d.telefone()); c.whatsapp = digitos(d.whatsapp());
    c.cpf = digitos(d.cpf()); c.cep = digitos(d.cep()); c.endereco = d.endereco(); c.bairro = d.bairro();
    c.cidade = d.cidade(); c.estado = d.estado(); c.observacoes = d.observacoes();
    if (c.telefone == null || c.telefone.length() < 10 || c.telefone.length() > 13)
      throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Telefone inválido");
    c.atualizadoEm = Instant.now();
    return Resposta.de(repo.save(c));
  }
  private static String digitos(String v) {
    if (v == null) return null;
    var n = v.replaceAll("\\D", "");
    return n.isEmpty() ? null : n;
  }
}
