package com.ticketpass.exception;

import lombok.Getter;

/**
 * Thrown when a requested entity (event, ticket type, or ticket) cannot be found.
 */
@Getter
public class ResourceNotFoundException extends RuntimeException {

    private final String code = "RESOURCE_NOT_FOUND";

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
