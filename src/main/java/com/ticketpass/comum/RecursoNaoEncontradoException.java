package com.ticketpass.comum;

import lombok.Getter;

/**
 * Exceção lançada quando um recurso pedido (evento, tipo de bilhete ou bilhete) não existe.
 */
@Getter
public class RecursoNaoEncontradoException extends RuntimeException {

    private final String codigo = "RECURSO_NAO_ENCONTRADO";

    public RecursoNaoEncontradoException(String mensagem) {
        super(mensagem);
    }
}
