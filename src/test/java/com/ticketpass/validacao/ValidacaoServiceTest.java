package com.ticketpass.validacao;

import com.ticketpass.bilhete.Bilhete;
import com.ticketpass.bilhete.BilheteRepository;
import com.ticketpass.bilhete.EstadoBilhete;
import com.ticketpass.bilhete.TokenService;
import com.ticketpass.evento.Evento;
import com.ticketpass.evento.EventoService;
import com.ticketpass.evento.TipoBilhete;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Testes unitários do fluxo completo de validação (Fase 3) no {@link ValidacaoService}.
 */
@ExtendWith(MockitoExtension.class)
class ValidacaoServiceTest {

    @Mock
    private BilheteRepository bilheteRepository;

    @Mock
    private EventoService eventoService;

    @Mock
    private HistoricoService historicoService;

    private TokenService tokenService;
    private ValidacaoService validacaoService;

    @BeforeEach
    void configurar() {
        tokenService = new TokenService("chave-secreta-teste-ticketpass-com-pelo-menos-32-bytes", 6);
        validacaoService = new ValidacaoService(tokenService, bilheteRepository, eventoService, historicoService);
    }

    @Test
    void deveValidarBilheteComSucesso() {
        Bilhete bilhete = criarBilhete(1L, 10L, LocalDateTime.now().plusMinutes(30), EstadoBilhete.EMITIDO);
        String token = tokenService.gerar(bilhete);

        when(bilheteRepository.findById(1L)).thenReturn(Optional.of(bilhete));
        when(eventoService.estaAtivo(10L)).thenReturn(true);
        when(eventoService.dentroDaJanela(eq(bilhete.getEvento()), any())).thenReturn(true);
        when(bilheteRepository.marcarComoValidadoSeEmitido(eq(1L), any())).thenReturn(1);

        ValidacaoResponse resposta = validacaoService.validar(new ValidacaoRequest(token, "porta-1"));

        assertTrue(resposta.valido());
        assertEquals(ResultadoValidacao.SUCESSO, resposta.resultado());
        assertEquals("Maria João", resposta.titular());
        assertEquals("VIP", resposta.tipo());
        verify(historicoService).registar(eq(1L), eq(10L), eq(ResultadoValidacao.SUCESSO), any(), eq("porta-1"));
    }

    @Test
    void deveRejeitarSegundaLeituraComoJaUtilizado() {
        Bilhete bilhete = criarBilhete(1L, 10L, LocalDateTime.now().plusMinutes(30), EstadoBilhete.VALIDADO);
        String token = tokenService.gerar(bilhete);

        when(bilheteRepository.findById(1L)).thenReturn(Optional.of(bilhete));
        when(eventoService.estaAtivo(10L)).thenReturn(true);
        when(eventoService.dentroDaJanela(eq(bilhete.getEvento()), any())).thenReturn(true);
        // 0 linhas afetadas significa que já não estava EMITIDO
        when(bilheteRepository.marcarComoValidadoSeEmitido(eq(1L), any())).thenReturn(0);

        ValidacaoResponse resposta = validacaoService.validar(new ValidacaoRequest(token, "porta-1"));

        assertFalse(resposta.valido());
        assertEquals(ResultadoValidacao.JA_UTILIZADO, resposta.resultado());
        verify(historicoService).registar(eq(1L), eq(10L), eq(ResultadoValidacao.JA_UTILIZADO), any(), eq("porta-1"));
    }

    @Test
    void deveRejeitarTokenFalso() {
        ValidacaoResponse resposta = validacaoService.validar(new ValidacaoRequest("token.falso.123", "porta-2"));

        assertFalse(resposta.valido());
        assertEquals(ResultadoValidacao.INVALIDO, resposta.resultado());
        verify(historicoService).registar(eq(null), eq(null), eq(ResultadoValidacao.INVALIDO), any(), eq("porta-2"));
    }

    @Test
    void deveRejeitarTokenExpirado() {
        Bilhete bilhete = criarBilhete(1L, 10L, LocalDateTime.now().minusDays(2), EstadoBilhete.EMITIDO);
        String tokenExpirado = tokenService.gerar(bilhete);

        ValidacaoResponse resposta = validacaoService.validar(new ValidacaoRequest(tokenExpirado, "porta-1"));

        assertFalse(resposta.valido());
        assertEquals(ResultadoValidacao.INVALIDO, resposta.resultado());
        verify(historicoService).registar(eq(null), eq(null), eq(ResultadoValidacao.INVALIDO), any(), eq("porta-1"));
    }

    @Test
    void deveRejeitarBilheteCancelado() {
        Bilhete bilhete = criarBilhete(1L, 10L, LocalDateTime.now().plusMinutes(30), EstadoBilhete.CANCELADO);
        String token = tokenService.gerar(bilhete);

        when(bilheteRepository.findById(1L)).thenReturn(Optional.of(bilhete));
        when(eventoService.estaAtivo(10L)).thenReturn(true);
        when(eventoService.dentroDaJanela(eq(bilhete.getEvento()), any())).thenReturn(true);

        ValidacaoResponse resposta = validacaoService.validar(new ValidacaoRequest(token, "porta-1"));

        assertFalse(resposta.valido());
        assertEquals(ResultadoValidacao.CANCELADO, resposta.resultado());
        verify(historicoService).registar(eq(1L), eq(10L), eq(ResultadoValidacao.CANCELADO), any(), eq("porta-1"));
    }

    @Test
    void deveRejeitarForaDaJanela() {
        Bilhete bilhete = criarBilhete(1L, 10L, LocalDateTime.now().plusDays(5), EstadoBilhete.EMITIDO);
        String token = tokenService.gerar(bilhete);

        when(bilheteRepository.findById(1L)).thenReturn(Optional.of(bilhete));
        when(eventoService.estaAtivo(10L)).thenReturn(true);
        when(eventoService.dentroDaJanela(eq(bilhete.getEvento()), any())).thenReturn(false);

        ValidacaoResponse resposta = validacaoService.validar(new ValidacaoRequest(token, "porta-1"));

        assertFalse(resposta.valido());
        assertEquals(ResultadoValidacao.FORA_DE_JANELA, resposta.resultado());
        verify(historicoService).registar(eq(1L), eq(10L), eq(ResultadoValidacao.FORA_DE_JANELA), any(), eq("porta-1"));
    }

    private Bilhete criarBilhete(Long bilheteId, Long eventoId, LocalDateTime dataEvento, EstadoBilhete estado) {
        Evento evento = new Evento();
        evento.setId(eventoId);
        evento.setDataHora(dataEvento);

        TipoBilhete tipo = new TipoBilhete();
        tipo.setId(2L);
        tipo.setNome("VIP");

        Bilhete bilhete = new Bilhete();
        bilhete.setId(bilheteId);
        bilhete.setEvento(evento);
        bilhete.setTipoBilhete(tipo);
        bilhete.setTitularNome("Maria João");
        bilhete.setCodigoUnico(UUID.randomUUID());
        bilhete.setEstado(estado);
        return bilhete;
    }
}
