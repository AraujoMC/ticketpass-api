package com.ticketpass.bilhete;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Repositório JPA para bilhetes, incluindo atualização atómica na validação.
 */
public interface BilheteRepository extends JpaRepository<Bilhete, Long> {

    Optional<Bilhete> findByCodigoUnico(UUID codigoUnico);

    // Atualiza o estado para VALIDADO apenas se ainda estiver EMITIDO.
    // Devolve 1 se validou agora, ou 0 se outro processo já o validou/cancelou antes.
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            UPDATE Bilhete b
            SET b.estado = com.ticketpass.bilhete.EstadoBilhete.VALIDADO,
                b.validadoEm = :agora
            WHERE b.id = :id
              AND b.estado = com.ticketpass.bilhete.EstadoBilhete.EMITIDO
            """)
    int marcarComoValidadoSeEmitido(@Param("id") Long id, @Param("agora") LocalDateTime agora);
}
