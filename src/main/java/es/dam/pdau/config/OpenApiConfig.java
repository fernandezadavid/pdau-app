package es.dam.pdau.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Datos que muestra Swagger UI y esquema Bearer (JWT) para el botón Authorize. */
@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI documentacionApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("pdau-app · API de tareas")
                        .version("0.0.1-SNAPSHOT")
                        .description("PDAU UT2.2 · David Fernández Amesnaou. GET público. Para escribir, token JWT de POST /api/auth/login."))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")));
    }
}
