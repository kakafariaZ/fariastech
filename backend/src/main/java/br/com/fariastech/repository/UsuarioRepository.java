package br.com.fariastech.repository;
import br.com.fariastech.entity.Usuario;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
  Optional<Usuario> findByEmailIgnoreCaseAndAtivoTrue(String email);
}
