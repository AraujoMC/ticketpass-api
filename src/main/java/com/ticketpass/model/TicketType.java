package com.ticketpass.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.math.BigDecimal;

/**
 * JPA entity representing a ticket tier or batch (e.g., VIP, Standard) in {@code ticket_type}.
 */
@Entity
@Table(name = "ticket_type")
@Getter
@Setter
@NoArgsConstructor
public class TicketType implements Serializable {

    private static  final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(nullable = false, length = 80)
    private String name;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "total_quantity", nullable = false)
    private Integer totalQuantity;

    @Column(name = "sold_quantity", nullable = false)
    private Integer soldQuantity = 0;

    // Computes remaining tickets available in this tier
    public int getAvailableQuantity() {
        return totalQuantity - soldQuantity;
    }
}
