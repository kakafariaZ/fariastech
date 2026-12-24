package br.com.fariastech.entity;
import jakarta.persistence.*;
@Entity @Table(name = "usuarios")
public class Usuario {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  public String nome;
  public String email;
  @Column(name = "senha_hash") public String senhaHash;
  public boolean ativo = true;
}
