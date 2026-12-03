package com.ticketpass.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload sent by a gate scanner when validating a ticket QR Code.
 */
public record ValidationRequest(
        @NotBlank(message = "Token is required")
        String token,

        @NotBlank(message = "Validator identifier is required")
        String validator
) {
}
