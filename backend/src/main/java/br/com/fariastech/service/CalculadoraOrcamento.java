package br.com.fariastech.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;

public final class CalculadoraOrcamento {
  private CalculadoraOrcamento() {}

  public record Peca(int quantidade, BigDecimal custoUnitario, BigDecimal precoUnitario) {}
  public record Totais(BigDecimal custoPecas, BigDecimal valorPecas, BigDecimal margemPecas, BigDecimal total) {}

  /** Vazio = polegada sem faixa definida; exige preenchimento manual. */
  public static Optional<BigDecimal> maoDeObraLed(int pol) {
    if (pol >= 32 && pol <= 42) return valor("200");
    if (pol >= 43 && pol <= 47) return valor("250");
    if (pol >= 50 && pol <= 55) return valor("300");
    if (pol > 55) return valor("400");
    return Optional.empty();
  }

  public static BigDecimal maoDeObraPlaca(BigDecimal valorTv) {
    exigirNaoNegativo(valorTv);
    return dinheiro(valorTv.multiply(new BigDecimal("0.30")));
  }

  /** A edição manual sempre prevalece sobre o valor calculado. */
  public static BigDecimal maoDeObraFinal(BigDecimal calculada, BigDecimal manual) {
    BigDecimal v = manual != null ? manual : calculada;
    exigirNaoNegativo(v);
    return dinheiro(v);
  }

  public static Totais totais(BigDecimal maoDeObra, List<Peca> pecas,
      BigDecimal frete, BigDecimal acrescimos, BigDecimal desconto) {
    for (BigDecimal v : new BigDecimal[] {maoDeObra, frete, acrescimos, desconto}) exigirNaoNegativo(v);
    BigDecimal custo = BigDecimal.ZERO, preco = BigDecimal.ZERO;
    for (Peca p : pecas) {
      if (p.quantidade() <= 0) throw new IllegalArgumentException("Quantidade inválida");
      exigirNaoNegativo(p.custoUnitario());
      exigirNaoNegativo(p.precoUnitario());
      BigDecimal q = BigDecimal.valueOf(p.quantidade());
      custo = custo.add(dinheiro(p.custoUnitario()).multiply(q));
      preco = preco.add(dinheiro(p.precoUnitario()).multiply(q));
    }
    BigDecimal total = dinheiro(maoDeObra).add(preco).add(dinheiro(frete))
        .add(dinheiro(acrescimos)).subtract(dinheiro(desconto));
    if (total.signum() < 0) throw new IllegalArgumentException("Desconto maior que o orçamento");
    return new Totais(dinheiro(custo), dinheiro(preco), dinheiro(preco.subtract(custo)), dinheiro(total));
  }

  private static Optional<BigDecimal> valor(String v) { return Optional.of(dinheiro(new BigDecimal(v))); }
  private static BigDecimal dinheiro(BigDecimal v) { return v.setScale(2, RoundingMode.HALF_UP); }
  private static void exigirNaoNegativo(BigDecimal v) {
    if (v == null || v.signum() < 0) throw new IllegalArgumentException("Valor ausente ou negativo");
  }
}
