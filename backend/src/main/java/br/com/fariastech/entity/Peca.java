package br.com.fariastech.entity;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
@Embeddable
public class Peca {
  public String nome, linkReferencia, observacoes;
  public int quantidade;
  public BigDecimal custoUnitario, precoCobradoUnitario;
}
