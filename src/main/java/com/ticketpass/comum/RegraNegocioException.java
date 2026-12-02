package com.ticketpass.comum;

import lombok.Getter;

/**
 * Exceção lançada quando uma regra de negócio é violada
 * (ex.: evento lotado, viagem sem destino ou bilhete já cancelado).
 */
@Getter
public class RegraNegocioException extends RuntimeException {

    private final String codigo;

    public RegraNegocioException(String mensagem) {
        this("REGRA_NEGOCIO", mensagem);
    }

    public RegraNegocioException(String codigo, String mensagem) {
        super(mensagem);
        this.codigo = codigo;
    }
}
