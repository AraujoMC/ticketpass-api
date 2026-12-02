package com.ticketpass;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Classe principal que arranca a aplicação Spring Boot TicketPass API.
 * O pacote raiz {@code com.ticketpass} agrupa os módulos:
 * evento, bilhete, validacao, relatorio e comum.
 */
@SpringBootApplication
@OpenAPIDefinition(
        info = @Info(
                title = "TicketPass API",
                version = "0.3.0",
                description = "API para emissão, geração de QR Code e validação de bilhetes digitais (MVP - Fases 0 a 3)"
        )
)
public class TicketpassApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(TicketpassApiApplication.class, args);
    }
}
