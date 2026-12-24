package br.com.fariastech.controller;

import br.com.fariastech.repository.UsuarioRepository;
import br.com.fariastech.security.SecurityConfig;
import java.time.*;
import java.util.Map;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController @RequestMapping("/api/auth")
public class AuthController {
  record Login(String email, String senha) {}
  private final UsuarioRepository repo;
  private final PasswordEncoder senhas;
  private final JwtEncoder jwt;

  AuthController(UsuarioRepository repo, PasswordEncoder senhas, JwtEncoder jwt) {
    this.repo = repo; this.senhas = senhas; this.jwt = jwt;
  }

  @GetMapping("/csrf") CsrfToken csrf(CsrfToken token) { return token; }

  @PostMapping("/login") ResponseEntity<?> login(@RequestBody Login l) {
    var u = repo.findByEmailIgnoreCaseAndAtivoTrue(l.email()).orElse(null);
    if (u == null || l.senha() == null || !senhas.matches(l.senha(), u.senhaHash))
      return ResponseEntity.status(401).body(Map.of("erro", "E-mail ou senha inválidos"));
    var agora = Instant.now();
    var claims = JwtClaimsSet.builder().subject(u.email).issuedAt(agora)
        .expiresAt(agora.plus(Duration.ofHours(8))).build();
    var token = jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));
    return cookie(token.getTokenValue(), Duration.ofHours(8));
  }

  @PostMapping("/logout") ResponseEntity<?> logout() { return cookie("", Duration.ZERO); }

  @GetMapping("/me") Map<String, String> me(Authentication a) { return Map.of("email", a.getName()); }

  private ResponseEntity<?> cookie(String valor, Duration duracao) {
    var c = ResponseCookie.from(SecurityConfig.COOKIE, valor).httpOnly(true).secure(true)
        .sameSite("Strict").path("/").maxAge(duracao).build();
    return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, c.toString()).build();
  }
}
