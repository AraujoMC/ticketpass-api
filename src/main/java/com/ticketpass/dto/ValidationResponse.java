package com.ticketpass.dto;

import com.ticketpass.model.ValidationResult;

/**
 * Clear gate-scanner response indicating whether entry is allowed,
 * the ticket holder name, ticket tier, and rejection reason if denied.
 */
public record ValidationResponse(
        boolean valid,
        ValidationResult result,
        String message,
        String holder,
        String ticketType
) {
    public static ValidationResponse accepted(String holder, String ticketType) {
        return new ValidationResponse(true, ValidationResult.SUCCESS, "Ticket is valid.", holder, ticketType);
    }

    public static ValidationResponse rejected(ValidationResult result, String message) {
        return new ValidationResponse(false, result, message, null, null);
    }
}
