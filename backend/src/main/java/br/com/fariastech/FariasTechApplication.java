package br.com.fariastech;

import java.util.Arrays;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationEnvironmentPreparedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.Environment;

@SpringBootApplication
public class FariasTechApplication {
  public static void main(String[] args) {
    var app = new SpringApplication(FariasTechApplication.class);
    app.addListeners((ApplicationListener<ApplicationEnvironmentPreparedEvent>) e ->
        validarPerfis(e.getEnvironment()));
    app.run(args);
  }

  static void validarPerfis(Environment env) {
    var perfis = Arrays.asList(env.getActiveProfiles());
    if (!perfis.contains("local")) {
      return;
    }
    boolean ambienteProducao = perfis.contains("prod")
        || env.containsProperty("RENDER")
        || env.containsProperty("RAILWAY_ENVIRONMENT")
        || env.containsProperty("RAILWAY_PROJECT_ID");
    if (ambienteProducao) {
      throw new IllegalStateException("O perfil 'local' não pode ser ativado em produção.");
    }
  }
}
