package com.ticketpass.validacao;

/**
 * Resultados possíveis de uma tentativa de validação na porta.
 * Partilhado também com o módulo de relatórios.
 */
public enum ResultadoValidacao {
    SUCESSO,
    INVALIDO,
    INEXISTENTE,
    JA_UTILIZADO,
    CANCELADO,
    EVENTO_INACTIVO,
    FORA_DE_JANELA
}
