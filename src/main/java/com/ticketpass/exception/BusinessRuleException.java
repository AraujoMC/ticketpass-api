package com.ticketpass.exception;

import lombok.Getter;

/**
 * Thrown when a domain business rule is violated
 * (e.g., sold-out event, trip missing destination, or double ticket cancellation).
 */
@Getter
public class BusinessRuleException extends RuntimeException {

    private final String code;

    public BusinessRuleException(String message) {
        this("BUSINESS_RULE_VIOLATION", message);
    }

    public BusinessRuleException(String code, String message) {
        super(message);
        this.code = code;
    }
}
