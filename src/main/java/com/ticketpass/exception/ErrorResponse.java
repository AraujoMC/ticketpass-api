package com.ticketpass.exception;

import java.time.LocalDateTime;

/**
 * Standardized error payload returned by all REST endpoints on failure.
 */
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String code,
        String message
) {
}
