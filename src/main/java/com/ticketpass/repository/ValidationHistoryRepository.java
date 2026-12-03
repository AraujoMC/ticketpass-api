package com.ticketpass.repository;

import com.ticketpass.model.ValidationHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * JPA repository for {@link ValidationHistory} audit entries.
 */
public interface ValidationHistoryRepository extends JpaRepository<ValidationHistory, Long> {

    List<ValidationHistory> findByEventIdOrderByValidatedAtDesc(Long eventId);
}
