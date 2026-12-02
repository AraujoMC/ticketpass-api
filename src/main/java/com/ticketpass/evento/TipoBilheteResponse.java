package com.ticketpass.evento;

import java.math.BigDecimal;

/**
 * Dados devolvidos sobre um tipo de bilhete e o seu stock atual.
 */
public record TipoBilheteResponse(
        Long id,
        String nome,
        BigDecimal preco,
        Integer quantidadeTotal,
        Integer quantidadeVendida,
        Integer disponivel
) {
    // Converte a entidade TipoBilhete num DTO de resposta
    public static TipoBilheteResponse de(TipoBilhete tipo) {
        return new TipoBilheteResponse(
                tipo.getId(),
                tipo.getNome(),
                tipo.getPreco(),
                tipo.getQuantidadeTotal(),
                tipo.getQuantidadeVendida(),
                tipo.getDisponivel()
        );
    }
}
