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
  record Dados(
      @NotBlank(message = "Nome é obrigatório") String nome,
      @NotBlank(message = "Telefone é obrigatório") String telefone,
      String whatsapp,
      String cpf,
      String endereco,
      String bairro,
      String cidade,
      @Size(min = 2, max = 2, message = "UF deve ter 2 letras") String estado,
      String cep,
      String observacoes) {}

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
    return repo.findById(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cliente não encontrado"));
  }

  private Resposta salvar(Cliente c, Dados d) {
    c.nome = d.nome().trim();
    c.telefone = digitos(d.telefone());
    c.whatsapp = digitos(d.whatsapp());
    c.cpf = digitos(d.cpf());
    c.cep = digitos(d.cep());
    c.endereco = texto(d.endereco());
    c.bairro = texto(d.bairro());
    c.cidade = texto(d.cidade());
    c.estado = d.estado() == null || d.estado().isBlank() ? null : d.estado().trim().toUpperCase();
    c.observacoes = texto(d.observacoes());

    if (c.telefone == null || c.telefone.length() < 10 || c.telefone.length() > 13) {
      throw new IllegalArgumentException("Telefone inválido: informe DDD e número (10 a 13 dígitos)");
    }
    if (c.whatsapp != null && (c.whatsapp.length() < 10 || c.whatsapp.length() > 13)) {
      throw new IllegalArgumentException("WhatsApp inválido: informe DDD e número (10 a 13 dígitos)");
    }
    if (c.cep != null && c.cep.length() != 8) {
      throw new IllegalArgumentException("CEP inválido: informe os 8 dígitos");
    }
    if (c.cpf != null) {
      if (c.cpf.length() != 11) {
        throw new IllegalArgumentException("CPF inválido: informe os 11 dígitos");
      }
      boolean duplicado = c.id == null ? repo.existsByCpf(c.cpf) : repo.existsByCpfAndIdNot(c.cpf, c.id);
      if (duplicado) {
        throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um cliente cadastrado com este CPF");
      }
    }
    c.atualizadoEm = Instant.now();
    return Resposta.de(repo.save(c));
  }

  private static String digitos(String v) {
    if (v == null) return null;
    var n = v.replaceAll("\\D", "");
    return n.isEmpty() ? null : n;
  }

  private static String texto(String v) {
    if (v == null) return null;
    var t = v.trim();
    return t.isEmpty() ? null : t;
  }
}
