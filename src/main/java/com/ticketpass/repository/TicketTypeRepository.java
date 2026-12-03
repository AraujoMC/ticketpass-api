package com.ticketpass.repository;

import com.ticketpass.model.TicketType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * JPA repository for {@link TicketType} tiers associated with an event.
 */
public interface TicketTypeRepository extends JpaRepository<TicketType, Long> {

    List<TicketType> findByEventId(Long eventId);

    Optional<TicketType> findByIdAndEventId(Long id, Long eventId);
}
