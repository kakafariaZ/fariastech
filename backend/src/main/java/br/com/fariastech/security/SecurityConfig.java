package br.com.fariastech.security;

import br.com.fariastech.entity.Usuario;
import br.com.fariastech.repository.UsuarioRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.*;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.OncePerRequestFilter;

@Configuration
public class SecurityConfig {
  public static final String COOKIE = "FT_TOKEN";

  private static SecretKeySpec chave(String s) {
    byte[] b = s.getBytes(StandardCharsets.UTF_8);
    if (b.length < 32) throw new IllegalStateException("JWT_SECRET precisa de 32 bytes ou mais");
    return new SecretKeySpec(b, "HmacSHA256");
  }

  @Bean JwtEncoder encoder(@Value("${JWT_SECRET}") String s) {
    return new NimbusJwtEncoder(new ImmutableSecret<>(chave(s)));
  }
  @Bean JwtDecoder decoder(@Value("${JWT_SECRET}") String s) {
    return NimbusJwtDecoder.withSecretKey(chave(s)).macAlgorithm(MacAlgorithm.HS256).build();
  }
  @Bean PasswordEncoder senhas() { return new BCryptPasswordEncoder(12); }

  @Bean SecurityFilterChain cadeia(HttpSecurity http, JwtDecoder decoder) throws Exception {
    var filtro = new OncePerRequestFilter() {
      @Override protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
          throws ServletException, IOException {
        if (req.getCookies() != null) for (Cookie c : req.getCookies()) {
          if (!c.getName().equals(COOKIE)) continue;
          try {
            var jwt = decoder.decode(c.getValue());
            SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(jwt.getSubject(), null, List.of()));
          } catch (JwtException e) { SecurityContextHolder.clearContext(); }
        }
        chain.doFilter(req, res);
      }
    };
    return http
        .cors(Customizer.withDefaults())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .csrf(c -> c.csrfTokenRepository(new CookieCsrfTokenRepository())
            .csrfTokenRequestHandler(new CsrfTokenRequestAttributeHandler()))
        .authorizeHttpRequests(a -> a
            .requestMatchers("/api/auth/login", "/api/auth/csrf", "/actuator/health", "/error").permitAll()
            .anyRequest().authenticated())
        .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
        .addFilterBefore(filtro, UsernamePasswordAuthenticationFilter.class)
        .build();
  }

  @Bean CorsConfigurationSource corsConfigurationSource(@Value("${APP_FRONTEND_URL:}") String frontendUrl) {
    var origens = Arrays.stream(frontendUrl.split(","))
        .map(String::trim)
        .map(s -> s.endsWith("/") ? s.substring(0, s.length() - 1) : s)
        .filter(s -> !s.isEmpty())
        .toList();
    if (origens.stream().anyMatch(o -> o.equals("*"))) {
      throw new IllegalStateException("APP_FRONTEND_URL não pode conter '*'");
    }
    var config = new CorsConfiguration();
    config.setAllowedOrigins(origens);
    config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    config.setAllowedHeaders(List.of("Content-Type", "X-CSRF-TOKEN", "X-XSRF-TOKEN", "Authorization"));
    config.setAllowCredentials(true);
    var source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/api/**", config);
    return source;
  }

  @Bean CommandLineRunner primeiroAdmin(UsuarioRepository repo, PasswordEncoder senhas,
      @Value("${ADMIN_NAME:}") String nome, @Value("${ADMIN_EMAIL:}") String email,
      @Value("${ADMIN_INITIAL_PASSWORD:}") String senha) {
    return args -> {
      if (repo.count() > 0) return;
      if (nome.isBlank() || email.isBlank() || senha.length() < 12)
        throw new IllegalStateException("Defina ADMIN_NAME, ADMIN_EMAIL e ADMIN_INITIAL_PASSWORD (12+ caracteres)");
      var u = new Usuario();
      u.nome = nome; u.email = email; u.senhaHash = senhas.encode(senha);
      repo.save(u);
    };
  }
}
