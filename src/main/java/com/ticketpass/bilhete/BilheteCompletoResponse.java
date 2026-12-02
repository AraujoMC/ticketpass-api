package com.ticketpass.bilhete;

/**
 * Resposta opcional da Fase 2 com todos os dados do bilhete e o QR Code pronto em Base64.
 */
public record BilheteCompletoResponse(
        BilheteResponse bilhete,
        String qrCodeBase64
) {
}
