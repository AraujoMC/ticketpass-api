package com.ticketpass.controller;

import com.ticketpass.dto.ValidationRequest;
import com.ticketpass.dto.ValidationResponse;
import com.ticketpass.service.ValidationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint used by gate scanners to validate ticket tokens at entry.
 */
@RestController
@RequestMapping("/api/validations")
@Tag(name = "Validations", description = "Gate validation of ticket JWT tokens")
public class ValidationController {

    private final ValidationService validationService;

    public ValidationController(ValidationService validationService) {
        this.validationService = validationService;
    }

    @PostMapping
    @Operation(summary = "Validate a ticket token scanned from a QR Code")
    public ResponseEntity<ValidationResponse> validate(@Valid @RequestBody ValidationRequest request) {
        return ResponseEntity.ok(validationService.validate(request));
    }
}
