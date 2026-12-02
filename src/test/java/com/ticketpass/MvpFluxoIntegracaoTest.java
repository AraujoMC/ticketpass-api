package com.ticketpass;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.MultiFormatReader;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.ticketpass.bilhete.EmitirBilheteRequest;
import com.ticketpass.evento.EventoRequest;
import com.ticketpass.evento.TipoBilheteRequest;
import com.ticketpass.evento.TipoEvento;
import com.ticketpass.validacao.ResultadoValidacao;
import com.ticketpass.validacao.ValidacaoHistorico;
import com.ticketpass.validacao.ValidacaoHistoricoRepository;
import com.ticketpass.validacao.ValidacaoRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Teste ponta a ponta do MVP (Fases 0 a 3):
 * criar evento -> adicionar tipo de bilhete -> emitir bilhete -> gerar QR ->
 * validar (sucesso) -> validar novamente (falha JA_UTILIZADO).
 */
@SpringBootTest
@AutoConfigureMockMvc
class MvpFluxoIntegracaoTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ValidacaoHistoricoRepository historicoRepository;

    @Test
    void deveExecutarFluxoCompletoDoMvp() throws Exception {
        // 1. Criar evento dentro da janela de validação (daqui a 30 minutos)
        EventoRequest eventoReq = new EventoRequest(
                "Conferência MVP",
                "Demonstração ponta a ponta",
                TipoEvento.EVENTO,
                "Centro de Convenções",
                null,
                LocalDateTime.now().plusMinutes(30),
                100
        );

        MvcResult eventoRes = mockMvc.perform(post("/api/eventos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(eventoReq)))
                .andExpect(status().isCreated())
                .andReturn();

        Long eventoId = objectMapper.readTree(eventoRes.getResponse().getContentAsString()).get("id").asLong();

        // 2. Criar tipo de bilhete VIP
        TipoBilheteRequest tipoReq = new TipoBilheteRequest("VIP", new BigDecimal("5000.00"), 20);
        MvcResult tipoRes = mockMvc.perform(post("/api/eventos/" + eventoId + "/tipos-bilhete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(tipoReq)))
                .andExpect(status().isCreated())
                .andReturn();

        Long tipoBilheteId = objectMapper.readTree(tipoRes.getResponse().getContentAsString()).get("id").asLong();

        // 3. Emitir bilhete
        EmitirBilheteRequest emitirReq = new EmitirBilheteRequest(
                eventoId, tipoBilheteId, "Carlos Mendes", "carlos@ticketpass.ao"
        );
        MvcResult bilheteRes = mockMvc.perform(post("/api/bilhetes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(emitirReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("EMITIDO"))
                .andReturn();

        JsonNode bilheteJson = objectMapper.readTree(bilheteRes.getResponse().getContentAsString());
        Long bilheteId = bilheteJson.get("id").asLong();

        // 4. Descarregar o QR Code PNG e descodificar o token JWT com ZXing
        MvcResult qrRes = mockMvc.perform(get("/api/bilhetes/" + bilheteId + "/qrcode"))
                .andExpect(status().isOk())
                .andReturn();

        BufferedImage imagem = ImageIO.read(new ByteArrayInputStream(qrRes.getResponse().getContentAsByteArray()));
        String tokenLidoDoQr = new MultiFormatReader()
                .decode(new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(imagem))))
                .getText();

        // 5. Primeira validação deve ser aceite
        mockMvc.perform(post("/api/validacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ValidacaoRequest(tokenLidoDoQr, "porta-principal"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(true))
                .andExpect(jsonPath("$.resultado").value("SUCESSO"))
                .andExpect(jsonPath("$.titular").value("Carlos Mendes"))
                .andExpect(jsonPath("$.tipo").value("VIP"));

        // 6. Segunda validação com o mesmo token deve falhar como JA_UTILIZADO
        mockMvc.perform(post("/api/validacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ValidacaoRequest(tokenLidoDoQr, "porta-principal"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(false))
                .andExpect(jsonPath("$.resultado").value("JA_UTILIZADO"));

        // 7. Confirmar que ambas as tentativas ficaram registadas no histórico
        List<ValidacaoHistorico> historico = historicoRepository.findByEventoIdOrderByDataHoraDesc(eventoId);
        assertEquals(2, historico.size());
        assertEquals(ResultadoValidacao.JA_UTILIZADO, historico.get(0).getResultado());
        assertEquals(ResultadoValidacao.SUCESSO, historico.get(1).getResultado());
    }
}
