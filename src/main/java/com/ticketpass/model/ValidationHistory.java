package com.ticketpass.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * JPA entity recording every gate validation attempt (successes and rejections)
 * in {@code validation_history}.
 */
@Entity
@Table(name = "validation_history")
@Getter
@Setter
@NoArgsConstructor
public class ValidationHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Nullable when the scanned token is forged or references a missing ticket
    @Column(name = "ticket_id")
    private Long ticketId;

    // Nullable when the event cannot be identified
    @Column(name = "event_id")
    private Long eventId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ValidationResult result;

    @Column(length = 255)
    private String reason;

    @Column(nullable = false, length = 100)
    private String validator;

    @Column(name = "validated_at", nullable = false)
    private LocalDateTime validatedAt;

    @PrePersist
    void onCreate() {
        if (this.validatedAt == null) {
            this.validatedAt = LocalDateTime.now();
        }
    }
}
