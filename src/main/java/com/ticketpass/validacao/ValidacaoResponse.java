package com.ticketpass.validacao;

/**
 * Resposta clara para o leitor de porta indicando se a entrada é permitida,
 * quem é o titular, qual o tipo de bilhete e o motivo em caso de recusa.
 */
public record ValidacaoResponse(
        boolean valido,
        ResultadoValidacao resultado,
        String mensagem,
        String titular,
        String tipo
) {
    public static ValidacaoResponse aceite(String titular, String tipo) {
        return new ValidacaoResponse(true, ResultadoValidacao.SUCESSO, "Bilhete válido.", titular, tipo);
    }

    public static ValidacaoResponse recusado(ResultadoValidacao resultado, String mensagem) {
        return new ValidacaoResponse(false, resultado, mensagem, null, null);
    }
}
