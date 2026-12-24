package br.com.fariastech.security;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class LoginRateLimiter {
  private static final int MAX_ENTRIES = 10_000;

  private record Tentativa(int falhas, long janelaInicioEpochSec) {}

  private final int maxAttempts;
  private final long windowSeconds;
  private final Map<String, Tentativa> tentativas = new ConcurrentHashMap<>();

  @Autowired
  public LoginRateLimiter(
      @Value("${app.auth.rate-limit.max-attempts:5}") int maxAttempts,
      @Value("${app.auth.rate-limit.window-seconds:300}") long windowSeconds) {
    this.maxAttempts = maxAttempts;
    this.windowSeconds = windowSeconds;
  }

  /** Retorna quantos segundos restam de bloqueio, ou 0 se permitido. */
  public long segundosBloqueado(String chave) {
    var t = tentativas.get(chave);
    if (t == null) {
      return 0;
    }
    long agora = Instant.now().getEpochSecond();
    long decorrido = agora - t.janelaInicioEpochSec();
    if (decorrido >= windowSeconds) {
      tentativas.remove(chave, t);
      return 0;
    }
    if (t.falhas() >= maxAttempts) {
      return Math.max(1, windowSeconds - decorrido);
    }
    return 0;
  }

  public void registrarFalha(String chave) {
    long agora = Instant.now().getEpochSecond();
    if (tentativas.size() > MAX_ENTRIES) {
      tentativas.entrySet().removeIf(e -> agora - e.getValue().janelaInicioEpochSec() >= windowSeconds);
    }
    tentativas.compute(chave, (k, atual) -> {
      if (atual == null || agora - atual.janelaInicioEpochSec() >= windowSeconds) {
        return new Tentativa(1, agora);
      }
      return new Tentativa(atual.falhas() + 1, atual.janelaInicioEpochSec());
    });
  }

  public void limpar(String chave) {
    tentativas.remove(chave);
  }
}
