package com.ticketpass.bilhete;

import com.ticketpass.evento.Evento;
import com.ticketpass.evento.TipoBilhete;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entidade JPA que representa um bilhete emitido na tabela {@code bilhete}.
 */
@Entity
@Table(name = "bilhete")
@Getter
@Setter
@NoArgsConstructor
public class Bilhete {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evento_id", nullable = false)
    private Evento evento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tipo_bilhete_id", nullable = false)
    private TipoBilhete tipoBilhete;

    @Column(name = "titular_nome", nullable = false, length = 150)
    private String titularNome;

    @Column(name = "titular_contacto", length = 100)
    private String titularContacto;

    // Identificador único usado como jti no JWT para rastrear o bilhete
    @Column(name = "codigo_unico", nullable = false, unique = true)
    private UUID codigoUnico;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private EstadoBilhete estado = EstadoBilhete.EMITIDO;

    // Controlo de concorrência optimista no Hibernate
    @Version
    @Column(nullable = false)
    private Long versao = 0L;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private LocalDateTime criadoEm;

    @Column(name = "validado_em")
    private LocalDateTime validadoEm;

    @PrePersist
    void aoCriar() {
        if (this.criadoEm == null) {
            this.criadoEm = LocalDateTime.now();
        }
    }
}
