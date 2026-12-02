package com.ticketpass.evento;

import com.ticketpass.comum.RegraNegocioException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Testes unitários das regras de negócio do {@link EventoService}.
 */
@ExtendWith(MockitoExtension.class)
class EventoServiceTest {

    @Mock
    private EventoRepository eventoRepository;

    @Mock
    private TipoBilheteRepository tipoBilheteRepository;

    private EventoService eventoService;

    @BeforeEach
    void configurar() {
        // Janela configurada: 2h antes até 6h depois
        eventoService = new EventoService(eventoRepository, tipoBilheteRepository, 2, 6);
    }

    @Test
    void deveCriarEventoValido() {
        EventoRequest request = new EventoRequest(
                "Concerto de Abertura",
                "Música ao vivo",
                TipoEvento.EVENTO,
                "Luanda",
                null,
                LocalDateTime.now().plusDays(5),
                200
        );

        when(eventoRepository.save(any(Evento.class))).thenAnswer(inv -> {
            Evento e = inv.getArgument(0);
            e.setId(1L);
            return e;
        });

        EventoResponse resposta = eventoService.criar(request);

        assertEquals(1L, resposta.id());
        assertEquals(EstadoEvento.ATIVO, resposta.estado());
        assertEquals(200, resposta.vagasDisponiveis());
    }

    @Test
    void deveRejeitarViagemSemDestino() {
        EventoRequest request = new EventoRequest(
                "Expresso Sul",
                null,
                TipoEvento.VIAGEM,
                "Luanda",
                "   ",
                LocalDateTime.now().plusDays(2),
                50
        );

        assertThrows(RegraNegocioException.class, () -> eventoService.criar(request));
    }

    @Test
    void deveRejeitarDataNoPassado() {
        EventoRequest request = new EventoRequest(
                "Evento Antigo",
                null,
                TipoEvento.EVENTO,
                "Benguela",
                null,
                LocalDateTime.now().minusHours(1),
                100
        );

        assertThrows(RegraNegocioException.class, () -> eventoService.criar(request));
    }

    @Test
    void naoDevePermitirTiposDeBilheteAcimaDaCapacidade() {
        Evento evento = criarEventoEntidade(10L, EstadoEvento.ATIVO, 100);

        TipoBilhete loteExistente = new TipoBilhete();
        loteExistente.setQuantidadeTotal(80);

        when(eventoRepository.findById(10L)).thenReturn(Optional.of(evento));
        when(tipoBilheteRepository.findByEventoId(10L)).thenReturn(List.of(loteExistente));

        TipoBilheteRequest novoLote = new TipoBilheteRequest("VIP", new BigDecimal("5000"), 30);

        assertThrows(RegraNegocioException.class,
                () -> eventoService.adicionarTipoBilhete(10L, novoLote));
    }

    @Test
    void naoDeveEditarEventoCanceladoOuEncerrado() {
        Evento cancelado = criarEventoEntidade(1L, EstadoEvento.CANCELADO, 100);
        when(eventoRepository.findById(1L)).thenReturn(Optional.of(cancelado));

        EventoRequest request = new EventoRequest(
                "Novo Título", null, TipoEvento.EVENTO, "Luanda", null,
                LocalDateTime.now().plusDays(3), 100
        );

        assertThrows(RegraNegocioException.class, () -> eventoService.atualizar(1L, request));
    }

    @Test
    void deveRespeitarJanelaDeValidacao() {
        LocalDateTime horaEvento = LocalDateTime.of(2026, 12, 10, 20, 0);
        Evento evento = criarEventoEntidade(1L, EstadoEvento.ATIVO, 100);
        evento.setDataHora(horaEvento);

        assertTrue(eventoService.dentroDaJanela(evento, horaEvento.minusHours(2)));
        assertTrue(eventoService.dentroDaJanela(evento, horaEvento.plusHours(6)));
        assertFalse(eventoService.dentroDaJanela(evento, horaEvento.minusHours(2).minusMinutes(1)));
        assertFalse(eventoService.dentroDaJanela(evento, horaEvento.plusHours(6).plusMinutes(1)));
    }

    private Evento criarEventoEntidade(Long id, EstadoEvento estado, int capacidade) {
        Evento e = new Evento();
        e.setId(id);
        e.setTitulo("Teste");
        e.setTipo(TipoEvento.EVENTO);
        e.setLocalOrigem("Luanda");
        e.setDataHora(LocalDateTime.now().plusDays(1));
        e.setCapacidade(capacidade);
        e.setEstado(estado);
        return e;
    }
}
