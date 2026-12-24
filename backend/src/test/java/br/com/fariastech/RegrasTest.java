package br.com.fariastech;

import static br.com.fariastech.service.CalculadoraOrcamento.*;
import static org.junit.jupiter.api.Assertions.*;

import br.com.fariastech.entity.StatusOs;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;

class RegrasTest {
  static BigDecimal d(String v) { return new BigDecimal(v); }

  @Test void led() {
    assertEquals(d("250.00"), maoDeObraLed(43).orElseThrow());
    assertEquals(d("400.00"), maoDeObraLed(65).orElseThrow());
    assertTrue(maoDeObraLed(48).isEmpty());
    assertEquals(d("200.00"), maoDeObraLed(39).orElseThrow());
    assertEquals(d("200.00"), maoDeObraLed(42).orElseThrow());
    assertTrue(maoDeObraLed(31).isEmpty());
  }
  @Test void placaEEdicaoManual() {
    assertEquals(d("450.00"), maoDeObraPlaca(d("1500")));
    assertEquals(d("380.00"), maoDeObraFinal(d("450"), d("380")));
  }
  @Test void totalComPecas() {
    var t = totais(d("200"), List.of(new Peca(2, d("50"), d("80"))), d("10"), d("5"), d("15"));
    assertEquals(d("360.00"), t.total());
    assertEquals(d("60.00"), t.margemPecas());
  }
  @Test void naoEntregaEmBancada() {
    assertFalse(StatusOs.EM_BANCADA.podeIrPara(StatusOs.ENTREGUE));
  }
}
