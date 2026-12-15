package com.ticketpass.model;

/**
 * Possible outcomes of a gate validation attempt.
 * Shared with the audit history and future reporting module.
 */
public enum ValidationResult {
    SUCCESS,
    INVALID,
    NOT_FOUND,
    ALREADY_USED,
    CANCELLED,
    EVENT_INACTIVE,
    OUTSIDE_WINDOW,
    VALIDATION_IN_PROGRESS
}
