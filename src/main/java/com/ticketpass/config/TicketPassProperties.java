package com.ticketpass.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Type-safe binding for {@code ticketpass.*} settings declared in {@code application.yml}.
 */
@Validated
@ConfigurationProperties(prefix = "ticketpass")
public record TicketPassProperties(
        @Valid Token token,
        @Valid Validation validation
) {
    /**
     * JWT signing and expiration settings.
     */
    public record Token(
            @NotBlank String secret,
            @PositiveOrZero long expirationMarginHours
    ) {
    }

    /**
     * Allowed gate validation time window around the event start time.
     */
    public record Validation(
            @PositiveOrZero long windowBeforeHours,
            @PositiveOrZero long windowAfterHours
    ) {
    }
}
