package com.ticketpass.evento;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Repositório JPA para consultar e filtrar eventos com paginação.
 */
public interface EventoRepository extends JpaRepository<Evento, Long> {

    // Filtra opcionalmente por tipo e estado; quando nulos, devolve todos
    @Query("""
            SELECT e FROM Evento e
            WHERE (:tipo IS NULL OR e.tipo = :tipo)
              AND (:estado IS NULL OR e.estado = :estado)
            """)
    Page<Evento> buscarComFiltros(
            @Param("tipo") TipoEvento tipo,
            @Param("estado") EstadoEvento estado,
            Pageable pageable
    );
}
