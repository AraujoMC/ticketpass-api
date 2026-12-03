package com.ticketpass.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures OpenAPI / Swagger metadata exposed at {@code /swagger-ui.html}.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI ticketPassOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("TicketPass API")
                        .version("0.3.0")
                        .description("REST API for issuing, QR Code generation, and gate validation of digital tickets (Phases 0-3 MVP)"));
    }
}
