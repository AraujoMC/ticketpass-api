package com.ticketpass.repository;

import com.ticketpass.model.Event;
import com.ticketpass.model.EventStatus;
import com.ticketpass.model.EventType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * JPA repository for querying and filtering {@link Event} records.
 */
public interface EventRepository extends JpaRepository<Event, Long> {

    // Filters events optionally by type and status; null parameters match all records
    @Query("""
            SELECT e FROM Event e
            WHERE (:type IS NULL OR e.type = :type)
              AND (:status IS NULL OR e.status = :status)
            """)
    Page<Event> findWithFilters(
            @Param("type") EventType type,
            @Param("status") EventStatus status,
            Pageable pageable
    );
}
