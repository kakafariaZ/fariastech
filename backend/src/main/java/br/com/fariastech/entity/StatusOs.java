package br.com.fariastech.entity;

public enum StatusOs {
  ORCAMENTO, AGUARDANDO_APROVACAO, APROVADO, EM_BANCADA, PRONTO, ENTREGUE, RECUSADO;

  public boolean podeIrPara(StatusOs novo) {
    return switch (this) {
      case ORCAMENTO -> novo == AGUARDANDO_APROVACAO || novo == APROVADO || novo == RECUSADO;
      case AGUARDANDO_APROVACAO -> novo == APROVADO || novo == RECUSADO;
      case APROVADO -> novo == EM_BANCADA;
      case EM_BANCADA -> novo == PRONTO;
      case PRONTO -> novo == ENTREGUE;
      case ENTREGUE, RECUSADO -> false;
    };
  }
}
