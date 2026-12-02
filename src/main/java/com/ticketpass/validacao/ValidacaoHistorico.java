package com.ticketpass.validacao;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Entidade JPA que guarda o registo de auditoria de cada tentativa de validação
 * na tabela {@code validacao_historico} (sucessos e falhas).
 */
@Entity
@Table(name = "validacao_historico")
@Getter
@Setter
@NoArgsConstructor
public class ValidacaoHistorico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Pode ser nulo quando o token é inválido ou o bilhete não existe
    @Column(name = "bilhete_id")
    private Long bilheteId;

    // Pode ser nulo quando não foi possível identificar o evento
    @Column(name = "evento_id")
    private Long eventoId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ResultadoValidacao resultado;

    @Column(length = 255)
    private String motivo;

    @Column(nullable = false, length = 100)
    private String validador;

    @Column(name = "data_hora", nullable = false)
    private LocalDateTime dataHora;

    @PrePersist
    void aoCriar() {
        if (this.dataHora == null) {
            this.dataHora = LocalDateTime.now();
        }
    }
}
