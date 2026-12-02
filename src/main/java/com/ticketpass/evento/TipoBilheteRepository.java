package com.ticketpass.evento;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repositório JPA para os tipos de bilhete de um evento.
 */
public interface TipoBilheteRepository extends JpaRepository<TipoBilhete, Long> {

    List<TipoBilhete> findByEventoId(Long eventoId);

    Optional<TipoBilhete> findByIdAndEventoId(Long id, Long eventoId);
}
