package com.ticketpass.bilhete;

import com.ticketpass.comum.RegraNegocioException;
import com.ticketpass.evento.EstadoEvento;
import com.ticketpass.evento.Evento;
import com.ticketpass.evento.EventoService;
import com.ticketpass.evento.TipoBilhete;
import com.ticketpass.evento.TipoBilheteRepository;
import com.ticketpass.evento.TipoEvento;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Testes unitários da emissão e cancelamento de bilhetes no {@link BilheteService}.
 */
@ExtendWith(MockitoExtension.class)
class BilheteServiceTest {

    @Mock
    private BilheteRepository bilheteRepository;

    @Mock
    private TipoBilheteRepository tipoBilheteRepository;

    @Mock
    private EventoService eventoService;

    private TokenService tokenService;
    private QrCodeService qrCodeService;
    private BilheteService bilheteService;

    @BeforeEach
    void configurar() {
        tokenService = new TokenService("chave-secreta-teste-ticketpass-com-pelo-menos-32-bytes", 6);
        qrCodeService = new QrCodeService();
        bilheteService = new BilheteService(
                bilheteRepository, tipoBilheteRepository, eventoService, tokenService, qrCodeService
        );
    }

    @Test
    void deveEmitirBilheteComSucesso() {
        Evento evento = criarEvento(1L, EstadoEvento.ATIVO);
        TipoBilhete tipo = criarTipoBilhete(10L, evento, 50, 0);

        when(eventoService.obterOuFalhar(1L)).thenReturn(evento);
        when(eventoService.estaAtivo(1L)).thenReturn(true);
        when(eventoService.vagasDisponiveis(1L)).thenReturn(50);
        when(tipoBilheteRepository.findByIdAndEventoId(10L, 1L)).thenReturn(Optional.of(tipo));
        when(bilheteRepository.save(any(Bilhete.class))).thenAnswer(inv -> {
            Bilhete b = inv.getArgument(0);
            b.setId(99L);
            return b;
        });

        BilheteResponse resposta = bilheteService.emitir(
                new EmitirBilheteRequest(1L, 10L, "Ana Silva", "ana@email.com")
        );

        assertEquals(99L, resposta.id());
        assertEquals(EstadoBilhete.EMITIDO, resposta.estado());
        assertNotNull(resposta.codigoUnico());
        assertNotNull(resposta.token());
        assertEquals(1, tipo.getQuantidadeVendida());
    }

    @Test
    void deveFalharQuandoEventoEstiverLotado() {
        Evento evento = criarEvento(1L, EstadoEvento.ATIVO);
        when(eventoService.obterOuFalhar(1L)).thenReturn(evento);
        when(eventoService.estaAtivo(1L)).thenReturn(true);
        when(eventoService.vagasDisponiveis(1L)).thenReturn(0);

        assertThrows(RegraNegocioException.class, () ->
                bilheteService.emitir(new EmitirBilheteRequest(1L, 10L, "Ana Silva", null)));
    }

    @Test
    void deveFalharQuandoEventoEstiverCancelado() {
        Evento evento = criarEvento(1L, EstadoEvento.CANCELADO);
        when(eventoService.obterOuFalhar(1L)).thenReturn(evento);
        when(eventoService.estaAtivo(1L)).thenReturn(false);

        assertThrows(RegraNegocioException.class, () ->
                bilheteService.emitir(new EmitirBilheteRequest(1L, 10L, "Ana Silva", null)));
    }

    @Test
    void deveFalharNoCancelamentoDuplo() {
        Evento evento = criarEvento(1L, EstadoEvento.ATIVO);
        TipoBilhete tipo = criarTipoBilhete(10L, evento, 50, 1);

        Bilhete bilhete = new Bilhete();
        bilhete.setId(5L);
        bilhete.setEvento(evento);
        bilhete.setTipoBilhete(tipo);
        bilhete.setTitularNome("João");
        bilhete.setCodigoUnico(UUID.randomUUID());
        bilhete.setEstado(EstadoBilhete.EMITIDO);

        when(bilheteRepository.findById(5L)).thenReturn(Optional.of(bilhete));
        when(bilheteRepository.save(any(Bilhete.class))).thenAnswer(inv -> inv.getArgument(0));

        // Primeiro cancelamento funciona
        BilheteResponse cancelado = bilheteService.cancelar(5L);
        assertEquals(EstadoBilhete.CANCELADO, cancelado.estado());

        // Segundo cancelamento deve lançar RegraNegocioException
        assertThrows(RegraNegocioException.class, () -> bilheteService.cancelar(5L));
    }

    private Evento criarEvento(Long id, EstadoEvento estado) {
        Evento e = new Evento();
        e.setId(id);
        e.setTitulo("Concerto");
        e.setTipo(TipoEvento.EVENTO);
        e.setLocalOrigem("Luanda");
        e.setDataHora(LocalDateTime.now().plusDays(2));
        e.setCapacidade(100);
        e.setEstado(estado);
        return e;
    }

    private TipoBilhete criarTipoBilhete(Long id, Evento evento, int total, int vendidos) {
        TipoBilhete t = new TipoBilhete();
        t.setId(id);
        t.setEvento(evento);
        t.setNome("VIP");
        t.setPreco(new BigDecimal("3000"));
        t.setQuantidadeTotal(total);
        t.setQuantidadeVendida(vendidos);
        return t;
    }
}
