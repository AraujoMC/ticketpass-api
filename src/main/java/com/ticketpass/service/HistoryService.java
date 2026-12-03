package com.ticketpass.service;

import com.ticketpass.model.ValidationHistory;
import com.ticketpass.model.ValidationResult;
import com.ticketpass.repository.ValidationHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persists an audit trail of every validation attempt (both accepted and rejected).
 */
@Service
public class HistoryService {

    private final ValidationHistoryRepository historyRepository;

    public HistoryService(ValidationHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    @Transactional
    public ValidationHistory record(
            Long ticketId,
            Long eventId,
            ValidationResult result,
            String reason,
            String validator
    ) {
        ValidationHistory entry = new ValidationHistory();
        entry.setTicketId(ticketId);
        entry.setEventId(eventId);
        entry.setResult(result);
        entry.setReason(reason);
        entry.setValidator(validator);
        return historyRepository.save(entry);
    }
}
