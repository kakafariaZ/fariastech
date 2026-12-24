package br.com.fariastech.entity;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
@Entity @Table(name = "orcamentos")
public class Orcamento {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  public String numero, tipoAparelho, marca, modelo, numeroSerie, defeitoRelatado, diagnostico, tipoServico,
      regraAplicada, linkReferencia, observacoes, status = "ORCAMENTO";
  public Long clienteId;
  public Integer polegadas, garantiaDias;
  public BigDecimal valorReferencia, maoDeObraCalculada, maoDeObra, custoPecas, valorPecas, frete, acrescimos, desconto, valorTotal;
  public boolean maoDeObraManual;
  public LocalDate prazoEntrega;
  public Instant criadoEm = Instant.now(), atualizadoEm = Instant.now();
  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "pecas_orcamento", joinColumns = @JoinColumn(name = "orcamento_id"))
  public List<Peca> pecas = new ArrayList<>();
}
