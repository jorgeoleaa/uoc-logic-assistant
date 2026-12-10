package dev.jorgeolea.logic.api.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** OpenAPI description shown in Swagger UI ({@code /swagger-ui.html}). */
@Configuration
public class OpenApiConfig {

  @Bean
  OpenAPI logicOpenApi() {
    return new OpenAPI()
        .info(
            new Info()
                .title("Asistente de Lógica UOC")
                .version("0.1.0")
                .description(
                    "Resuelve y comprueba ejercicios de lógica de enunciados con la notación y"
                        + " la precedencia de la UOC. Cada respuesta incluye los pasos."));
  }
}
