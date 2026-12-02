package com.ticketpass.bilhete;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.ticketpass.evento.Evento;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes da Fase 2: geração e validação de JWT + geração e leitura de QR Code (ZXing).
 */
class TokenEQRCodeTest {

    private TokenService tokenService;
    private QrCodeService qrCodeService;

    @BeforeEach
    void configurar() {
        tokenService = new TokenService("chave-secreta-teste-ticketpass-com-pelo-menos-32-bytes", 6);
        qrCodeService = new QrCodeService();
    }

    @Test
    void deveGerarEValidarTokenComClaimsCorretos() {
        Bilhete bilhete = criarBilhete(15L, 3L, LocalDateTime.now().plusDays(1));

        String token = tokenService.gerar(bilhete);
        TokenService.TokenPayload payload = tokenService.validar(token);

        assertEquals(15L, payload.bilheteId());
        assertEquals(3L, payload.eventoId());
        assertEquals(bilhete.getCodigoUnico(), payload.codigoUnico());
    }

    @Test
    void deveRejeitarTokenAdulterado() {
        Bilhete bilhete = criarBilhete(15L, 3L, LocalDateTime.now().plusDays(1));
        String token = tokenService.gerar(bilhete);

        // Altera o último caractere da assinatura JWT
        String adulterado = token.substring(0, token.length() - 1)
                + (token.endsWith("a") ? "b" : "a");

        assertThrows(JwtException.class, () -> tokenService.validar(adulterado));
    }

    @Test
    void deveRejeitarTokenExpirado() {
        // Evento antigo para que (dataHora + margem) já esteja no passado
        Bilhete bilhete = criarBilhete(15L, 3L, LocalDateTime.now().minusDays(2));
        String tokenExpirado = tokenService.gerar(bilhete);

        assertThrows(ExpiredJwtException.class, () -> tokenService.validar(tokenExpirado));
    }

    @Test
    void qrCodeDescodificadoDeveDevolverTokenOriginal() throws Exception {
        Bilhete bilhete = criarBilhete(42L, 7L, LocalDateTime.now().plusDays(3));
        String tokenOriginal = tokenService.gerar(bilhete);

        byte[] png = qrCodeService.gerarPng(tokenOriginal);
        assertTrue(png.length > 0);

        // Lê a imagem PNG e descodifica com MultiFormatReader do ZXing
        BufferedImage imagem = ImageIO.read(new ByteArrayInputStream(png));
        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(imagem)));
        Result resultado = new MultiFormatReader().decode(bitmap);

        assertEquals(tokenOriginal, resultado.getText());
    }

    private Bilhete criarBilhete(Long bilheteId, Long eventoId, LocalDateTime dataEvento) {
        Evento evento = new Evento();
        evento.setId(eventoId);
        evento.setDataHora(dataEvento);

        Bilhete bilhete = new Bilhete();
        bilhete.setId(bilheteId);
        bilhete.setEvento(evento);
        bilhete.setCodigoUnico(UUID.randomUUID());
        return bilhete;
    }
}
