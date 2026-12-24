package br.com.fariastech.repository;

import br.com.fariastech.entity.Cliente;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
  @Query("select c from Cliente c where c.arquivadoEm is null and (lower(c.nome) like lower(concat('%', :busca, '%')) or c.telefone like concat('%', :busca, '%'))")
  Page<Cliente> buscar(String busca, Pageable pagina);

  boolean existsByCpf(String cpf);

  boolean existsByCpfAndIdNot(String cpf, Long id);
}
