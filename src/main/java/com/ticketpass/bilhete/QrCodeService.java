package com.ticketpass.bilhete;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Map;

/**
 * Serviço que transforma o token JWT do bilhete numa imagem QR Code (PNG 300x300, nível M).
 */
@Service
public class QrCodeService {

    private static final int LARGURA_PX = 300;
    private static final int ALTURA_PX = 300;

    // Gera os bytes de uma imagem PNG contendo o QR Code do texto recebido
    public byte[] gerarPng(String conteudo) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            Map<EncodeHintType, Object> opcoes = Map.of(
                    EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M,
                    EncodeHintType.CHARACTER_SET, "UTF-8"
            );

            BitMatrix matriz = writer.encode(conteudo, BarcodeFormat.QR_CODE, LARGURA_PX, ALTURA_PX, opcoes);
            ByteArrayOutputStream saida = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matriz, "PNG", saida);
            return saida.toByteArray();
        } catch (WriterException | IOException ex) {
            throw new IllegalStateException("Não foi possível gerar o QR Code do bilhete.", ex);
        }
    }

    // Converte o QR Code PNG para Base64 (útil para respostas JSON completas)
    public String gerarBase64(String conteudo) {
        return Base64.getEncoder().encodeToString(gerarPng(conteudo));
    }
}
