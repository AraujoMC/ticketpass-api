package com.ticketpass.dto;

/**
 * Combined response containing ticket details and the Base64-encoded PNG QR Code.
 */
public record CompleteTicketResponse(
        TicketResponse ticket,
        String qrCodeBase64
) {
}
