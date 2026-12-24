package br.com.fariastech;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import br.com.fariastech.controller.AuthController;
import br.com.fariastech.controller.ClienteController;
import br.com.fariastech.controller.Erros;
import br.com.fariastech.controller.OrcamentoController;
import br.com.fariastech.entity.Usuario;
import br.com.fariastech.repository.ClienteRepository;
import br.com.fariastech.repository.OrcamentoRepository;
import br.com.fariastech.repository.UsuarioRepository;
import br.com.fariastech.security.LoginRateLimiter;
import br.com.fariastech.service.OrcamentoService;
import java.lang.reflect.Constructor;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class SegurancaEErrosTest {

  private static <T> T instanciar(Class<T> tipo, Object... args) throws Exception {
    for (Constructor<?> c : tipo.getDeclaredConstructors()) {
      if (c.getParameterCount() == args.length) {
        c.setAccessible(true);
        return tipo.cast(c.newInstance(args));
      }
    }
    throw new IllegalStateException("Construtor não encontrado para " + tipo.getName());
  }

  @SuppressWarnings("unchecked")
  private static <T> T proxy(Class<T> iface, java.util.function.BiFunction<String, Object[], Object> handler) {
    return (T) Proxy.newProxyInstance(
        iface.getClassLoader(),
        new Class<?>[] {iface},
        (obj, method, args) -> handler.apply(method.getName(), args));
  }

  @Test
  void bloqueiaPerfilLocalEmProducao() {
    var envProd = new MockEnvironment().withProperty("RENDER", "true");
    envProd.setActiveProfiles("local");
    assertThrows(IllegalStateException.class, () -> FariasTechApplication.validarPerfis(envProd));

    var envMisturado = new MockEnvironment();
    envMisturado.setActiveProfiles("local", "prod");
    assertThrows(IllegalStateException.class, () -> FariasTechApplication.validarPerfis(envMisturado));

    var envLocal = new MockEnvironment();
    envLocal.setActiveProfiles("local");
    assertDoesNotThrow(() -> FariasTechApplication.validarPerfis(envLocal));
  }

  @Test
  void rateLimitLoginECookieSeguro() throws Exception {
    var enc = new BCryptPasswordEncoder(4);
    var u = new Usuario();
    u.email = "admin@fariastech.com.br";
    u.senhaHash = enc.encode("SenhaForte1234");

    var repo = proxy(UsuarioRepository.class, (m, a) ->
        "findByEmailIgnoreCaseAndAtivoTrue".equals(m) && "admin@fariastech.com.br".equals(a[0])
            ? Optional.of(u)
            : Optional.empty());

    JwtEncoder jwtEncoder = params -> Jwt.withTokenValue("tok-teste")
        .header("alg", "HS256").subject(u.email).build();

    var limiter = new LoginRateLimiter(3, 300);
    var controller = instanciar(AuthController.class, repo, enc, jwtEncoder, limiter);
    MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new Erros()).build();

    mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.erro").value("Informe e-mail e senha"));

    String invalido = "{\"email\":\"admin@fariastech.com.br\",\"senha\":\"errada\"}";
    for (int i = 0; i < 3; i++) {
      mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(invalido))
          .andExpect(status().isUnauthorized());
    }
    mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(invalido))
        .andExpect(status().isTooManyRequests())
        .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
        .andExpect(jsonPath("$.erro", containsString("Muitas tentativas")));

    String valido = "{\"email\":\"admin@fariastech.com.br\",\"senha\":\"SenhaForte1234\"}";
    mvc.perform(post("/api/auth/login").with(req -> { req.setRemoteAddr("10.0.0.2"); return req; })
            .contentType(MediaType.APPLICATION_JSON).content(valido))
        .andExpect(status().isNoContent())
        .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("HttpOnly")))
        .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Secure")))
        .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("SameSite=Strict")));
  }

  @Test
  void errosClarosClienteEOrcamentoSem500() throws Exception {
    var clienteRepo = proxy(ClienteRepository.class, (m, a) -> {
      if ("existsByCpf".equals(m)) return "12345678901".equals(a[0]);
      if ("existsById".equals(m)) return false;
      return false;
    });
    var clienteCtrl = instanciar(ClienteController.class, clienteRepo);

    var orcRepo = proxy(OrcamentoRepository.class, (m, a) -> null);
    var orcService = instanciar(OrcamentoService.class, orcRepo, clienteRepo, null,
        new BigDecimal("100"), new BigDecimal("160"));
    var orcCtrl = instanciar(OrcamentoController.class, orcService, orcRepo);

    MockMvc mvc = MockMvcBuilders.standaloneSetup(clienteCtrl, orcCtrl)
        .setControllerAdvice(new Erros())
        .build();

    // Campos obrigatórios ausentes em cliente
    mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON).content("{\"nome\":\"\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.erro").exists());

    // Telefone inválido
    mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON)
            .content("{\"nome\":\"Maria\",\"telefone\":\"123\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.erro", containsString("Telefone inválido")));

    // CPF duplicado
    mvc.perform(post("/api/clientes").contentType(MediaType.APPLICATION_JSON)
            .content("{\"nome\":\"Maria\",\"telefone\":\"75999998888\",\"cpf\":\"123.456.789-01\"}"))
        .andExpect(status().isConflict())
        .andExpect(jsonPath("$.erro").value("Já existe um cliente cadastrado com este CPF"));

    // Campos obrigatórios ausentes em orçamento
    mvc.perform(post("/api/orcamentos").contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.erro").exists());

    // Cliente inexistente ao criar orçamento retorna 400 claro (sem 500)
    mvc.perform(post("/api/orcamentos").contentType(MediaType.APPLICATION_JSON)
            .content("{\"clienteId\":999,\"tipoAparelho\":\"TV\",\"defeitoRelatado\":\"Sem som\",\"tipoServico\":\"OUTRO\",\"maoDeObra\":150}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.erro").value("Cliente não encontrado"));

    // JSON malformado
    mvc.perform(post("/api/orcamentos").contentType(MediaType.APPLICATION_JSON).content("{invalido"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.erro").exists());
  }
}
