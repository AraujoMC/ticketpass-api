package com.ticketpass.evento;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Entidade JPA que representa uma categoria/lote de bilhete de um evento
 * (ex.: VIP, Normal, Executivo) na tabela {@code tipo_bilhete}.
 */
@Entity
@Table(name = "tipo_bilhete")
@Getter
@Setter
@NoArgsConstructor
public class TipoBilhete {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Evento ao qual este tipo de bilhete pertence
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evento_id", nullable = false)
    private Evento evento;

    @Column(nullable = false, length = 80)
    private String nome;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal preco;

    @Column(name = "quantidade_total", nullable = false)
    private Integer quantidadeTotal;

    @Column(name = "quantidade_vendida", nullable = false)
    private Integer quantidadeVendida = 0;

    // Calcula quantos bilhetes ainda estão disponíveis para emissão neste tipo
    public int getDisponivel() {
        return quantidadeTotal - quantidadeVendida;
    }
}
