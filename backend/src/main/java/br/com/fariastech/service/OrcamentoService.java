package br.com.fariastech.service;

import br.com.fariastech.entity.*;
import br.com.fariastech.repository.OrcamentoRepository;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service @Transactional
public class OrcamentoService {
  public record Dados(Long clienteId, String tipoAparelho, String marca, String modelo, Integer polegadas,
      String numeroSerie, String defeitoRelatado, String diagnostico, String tipoServico, BigDecimal valorReferencia,
      String linkReferencia, BigDecimal maoDeObra, List<Peca> pecas, BigDecimal frete, BigDecimal acrescimos,
      BigDecimal desconto, LocalDate prazoEntrega, Integer garantiaDias, String observacoes) {}

  private final OrcamentoRepository repo;
  private final JdbcClient jdbc;
  private final BigDecimal minSoftware, maxSoftware;

  OrcamentoService(OrcamentoRepository repo, JdbcClient jdbc,
      @Value("${SOFTWARE_MIN:100}") BigDecimal min, @Value("${SOFTWARE_MAX:160}") BigDecimal max) {
    this.repo = repo; this.jdbc = jdbc; this.minSoftware = min; this.maxSoftware = max;
  }

  public Orcamento obter(Long id) {
    return repo.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
  }

  public Orcamento salvar(Long id, Dados d) {
    var o = id == null ? new Orcamento() : aberto(id);
    if (id == null) o.numero = numero("ORC", "numero_orcamento_seq");
    boolean mesmoServico = Objects.equals(o.tipoServico, d.tipoServico());
    o.clienteId = d.clienteId(); o.tipoAparelho = d.tipoAparelho(); o.marca = d.marca(); o.modelo = d.modelo();
    o.polegadas = d.polegadas(); o.numeroSerie = d.numeroSerie(); o.defeitoRelatado = d.defeitoRelatado();
    o.diagnostico = d.diagnostico(); o.tipoServico = d.tipoServico(); o.valorReferencia = d.valorReferencia();
    o.linkReferencia = d.linkReferencia(); o.prazoEntrega = d.prazoEntrega(); o.garantiaDias = d.garantiaDias();
    o.observacoes = d.observacoes();

    BigDecimal calculada = switch (String.valueOf(d.tipoServico())) {
      case "TROCA_LED" -> d.polegadas() == null ? null : CalculadoraOrcamento.maoDeObraLed(d.polegadas()).orElse(null);
      case "PLACA" -> d.valorReferencia() == null ? null : CalculadoraOrcamento.maoDeObraPlaca(d.valorReferencia());
      default -> null;
    };
    BigDecimal manual = d.maoDeObra();
    if (manual == null && o.maoDeObraManual && mesmoServico) manual = o.maoDeObra;
    if (manual == null && calculada == null) throw new IllegalArgumentException("Informe a mão de obra");
    o.maoDeObraManual = manual != null;
    o.maoDeObraCalculada = calculada;
    o.regraAplicada = calculada == null ? "MANUAL" : d.tipoServico();
    o.maoDeObra = CalculadoraOrcamento.maoDeObraFinal(calculada, manual);
    if ("SOFTWARE".equals(d.tipoServico())
        && (o.maoDeObra.compareTo(minSoftware) < 0 || o.maoDeObra.compareTo(maxSoftware) > 0))
      throw new IllegalArgumentException("Atualização de software: de " + minSoftware + " a " + maxSoftware);

    o.pecas.clear();
    if (d.pecas() != null) o.pecas.addAll(d.pecas());
    o.frete = zero(d.frete()); o.acrescimos = zero(d.acrescimos()); o.desconto = zero(d.desconto());
    var t = CalculadoraOrcamento.totais(o.maoDeObra,
        o.pecas.stream().map(p -> new CalculadoraOrcamento.Peca(p.quantidade, p.custoUnitario, p.precoCobradoUnitario)).toList(),
        o.frete, o.acrescimos, o.desconto);
    o.custoPecas = t.custoPecas(); o.valorPecas = t.valorPecas(); o.valorTotal = t.total();
    o.atualizadoEm = Instant.now();
    return repo.save(o);
  }

  public Map<String, String> aprovar(Long id) {
    var o = aberto(id);
    o.status = "APROVADO";
    repo.saveAndFlush(o);
    var numero = numero("FT", "numero_os_seq");
    var osId = jdbc.sql("""
        insert into ordens_servico(orcamento_id, numero, data_entrada, previsao_entrega, diagnostico_tecnico, garantia_dias)
        values (?, ?, ?, ?, ?, ?) returning id""")
        .params(Arrays.asList(o.id, numero, LocalDate.now(ZoneId.of("America/Bahia")), o.prazoEntrega, o.diagnostico, o.garantiaDias))
        .query(Long.class).single();
    jdbc.sql("insert into historico_status(ordem_servico_id, status_novo) values (?, 'APROVADO')").param(osId).update();
    return Map.of("id", osId.toString(), "numero", numero);
  }

  public void recusar(Long id) { aberto(id).status = "RECUSADO"; }

  private Orcamento aberto(Long id) {
    var o = obter(id);
    if (!o.status.equals("ORCAMENTO") && !o.status.equals("AGUARDANDO_APROVACAO"))
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Orçamento já " + o.status.toLowerCase());
    return o;
  }
  private String numero(String prefixo, String sequencia) {
    long n = jdbc.sql("select nextval('" + sequencia + "')").query(Long.class).single();
    return "%s-%d-%04d".formatted(prefixo, LocalDate.now(ZoneId.of("America/Bahia")).getYear(), n);
  }
  private static BigDecimal zero(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }
}
