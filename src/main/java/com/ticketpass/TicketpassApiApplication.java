package com.ticketpass;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Application entry point for the TicketPass API.
 * Scans configuration properties under {@code com.ticketpass.config}.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class TicketpassApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(TicketpassApiApplication.class, args);
    }
}
