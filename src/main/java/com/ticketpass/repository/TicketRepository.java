package com.ticketpass.repository;

import com.ticketpass.model.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * JPA repository for {@link Ticket} records, including atomic gate check-in.
 */
public interface TicketRepository extends JpaRepository<Ticket, Long> {

    Optional<Ticket> findByUniqueCode(UUID uniqueCode);

    // Atomically transitions ISSUED -> VALIDATED; returns 1 on success or 0 if already used/cancelled
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Ticket t
            SET t.status = com.ticketpass.model.TicketStatus.VALIDATED,
                t.validatedAt = :now
            WHERE t.id = :id
              AND t.status = com.ticketpass.model.TicketStatus.ISSUED
            """)
    int markAsValidatedIfIssued(@Param("id") Long id, @Param("now") LocalDateTime now);
}
