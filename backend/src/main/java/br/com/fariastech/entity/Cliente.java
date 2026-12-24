package br.com.fariastech.entity;

import jakarta.persistence.*;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "clientes")
public class Cliente {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;
  public String nome, telefone, whatsapp, cpf, endereco, bairro, cidade, cep, observacoes;
  @JdbcTypeCode(SqlTypes.CHAR)
  @Column(length = 2, columnDefinition = "char(2)")
  public String estado;
  @Column(name = "criado_em")
  public Instant criadoEm = Instant.now();
  @Column(name = "atualizado_em")
  public Instant atualizadoEm = Instant.now();
  @Column(name = "arquivado_em")
  public Instant arquivadoEm;
}
