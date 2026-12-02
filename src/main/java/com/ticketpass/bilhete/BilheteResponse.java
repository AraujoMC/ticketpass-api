package com.ticketpass.bilhete;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Dados devolvidos pela API ao emitir ou consultar um bilhete.
 */
public record BilheteResponse(
        Long id,
        Long eventoId,
        String eventoTitulo,
        Long tipoBilheteId,
        String tipoBilheteNome,
        String titularNome,
        String titularContacto,
        UUID codigoUnico,
        EstadoBilhete estado,
        String token,
        LocalDateTime criadoEm,
        LocalDateTime validadoEm
) {
    // Converte a entidade Bilhete e o seu token JWT num DTO de resposta
    public static BilheteResponse de(Bilhete bilhete, String token) {
        return new BilheteResponse(
                bilhete.getId(),
                bilhete.getEvento().getId(),
                bilhete.getEvento().getTitulo(),
                bilhete.getTipoBilhete().getId(),
                bilhete.getTipoBilhete().getNome(),
                bilhete.getTitularNome(),
                bilhete.getTitularContacto(),
                bilhete.getCodigoUnico(),
                bilhete.getEstado(),
                token,
                bilhete.getCriadoEm(),
                bilhete.getValidadoEm()
        );
    }
}
