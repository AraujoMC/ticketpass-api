package com.ticketpass.evento;

import com.ticketpass.comum.RecursoNaoEncontradoException;
import com.ticketpass.comum.RegraNegocioException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Serviço responsável pelas regras de negócio de eventos, viagens e tipos de bilhete.
 */
@Service
public class EventoService {

    private final EventoRepository eventoRepository;
    private final TipoBilheteRepository tipoBilheteRepository;
    private final long janelaAntesHoras;
    private final long janelaDepoisHoras;

    public EventoService(
            EventoRepository eventoRepository,
            TipoBilheteRepository tipoBilheteRepository,
            @Value("${ticketpass.validacao.janela-antes-horas:2}") long janelaAntesHoras,
            @Value("${ticketpass.validacao.janela-depois-horas:6}") long janelaDepoisHoras
    ) {
        this.eventoRepository = eventoRepository;
        this.tipoBilheteRepository = tipoBilheteRepository;
        this.janelaAntesHoras = janelaAntesHoras;
        this.janelaDepoisHoras = janelaDepoisHoras;
    }

    // Cria um novo evento ou viagem aplicando as regras de domínio
    @Transactional
    public EventoResponse criar(EventoRequest request) {
        validarDadosEvento(request);

        Evento evento = new Evento();
        aplicarDados(evento, request);
        evento.setEstado(EstadoEvento.ATIVO);

        Evento salvo = eventoRepository.save(evento);
        return EventoResponse.de(salvo);
    }

    // Lista eventos com paginação e filtros opcionais por tipo e estado
    @Transactional(readOnly = true)
    public Page<EventoResponse> listar(TipoEvento tipo, EstadoEvento estado, Pageable pageable) {
        return eventoRepository.buscarComFiltros(tipo, estado, pageable)
                .map(EventoResponse::de);
    }

    // Devolve os detalhes de um evento ou lança 404 se não existir
    @Transactional(readOnly = true)
    public EventoResponse obterPorId(Long id) {
        return EventoResponse.de(obterOuFalhar(id));
    }

    // Atualiza um evento existente, impedindo edição se já estiver cancelado ou encerrado
    @Transactional
    public EventoResponse atualizar(Long id, EventoRequest request) {
        Evento evento = obterOuFalhar(id);
        garantirEditavel(evento);
        validarDadosEvento(request);

        // A nova capacidade não pode ficar abaixo do total já distribuído pelos tipos de bilhete
        int totalJaAlocado = evento.getTiposBilhete().stream()
                .mapToInt(TipoBilhete::getQuantidadeTotal)
                .sum();
        if (request.capacidade() < totalJaAlocado) {
            throw new RegraNegocioException(
                    "A capacidade (" + request.capacidade() + ") não pode ser inferior à soma dos tipos de bilhete já criados (" + totalJaAlocado + ")."
            );
        }

        aplicarDados(evento, request);
        return EventoResponse.de(eventoRepository.save(evento));
    }

    // Cancela um evento ativo
    @Transactional
    public EventoResponse cancelar(Long id) {
        Evento evento = obterOuFalhar(id);
        garantirEditavel(evento);

        evento.setEstado(EstadoEvento.CANCELADO);
        return EventoResponse.de(eventoRepository.save(evento));
    }

    // Adiciona um tipo de bilhete garantindo que a soma das quantidades não excede a capacidade
    @Transactional
    public TipoBilheteResponse adicionarTipoBilhete(Long eventoId, TipoBilheteRequest request) {
        Evento evento = obterOuFalhar(eventoId);
        garantirEditavel(evento);

        int totalAtual = tipoBilheteRepository.findByEventoId(eventoId).stream()
                .mapToInt(TipoBilhete::getQuantidadeTotal)
                .sum();

        if (totalAtual + request.quantidadeTotal() > evento.getCapacidade()) {
            throw new RegraNegocioException(
                    "A soma das quantidades dos tipos de bilhete (" + (totalAtual + request.quantidadeTotal())
                            + ") excede a capacidade do evento (" + evento.getCapacidade() + ")."
            );
        }

        TipoBilhete tipoBilhete = new TipoBilhete();
        tipoBilhete.setEvento(evento);
        tipoBilhete.setNome(request.nome().trim());
        tipoBilhete.setPreco(request.preco());
        tipoBilhete.setQuantidadeTotal(request.quantidadeTotal());
        tipoBilhete.setQuantidadeVendida(0);

        TipoBilhete salvo = tipoBilheteRepository.save(tipoBilhete);
        return TipoBilheteResponse.de(salvo);
    }

    // Lista todos os tipos de bilhete configurados para um evento
    @Transactional(readOnly = true)
    public List<TipoBilheteResponse> listarTiposBilhete(Long eventoId) {
        obterOuFalhar(eventoId);
        return tipoBilheteRepository.findByEventoId(eventoId).stream()
                .map(TipoBilheteResponse::de)
                .toList();
    }

    // Método auxiliar usado por outros módulos (Bilhete e Validação)
    @Transactional(readOnly = true)
    public Evento obterOuFalhar(Long id) {
        return eventoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Evento não encontrado com id: " + id));
    }

    // Indica se o evento está ativo (Fase 1 e Fase 3)
    @Transactional(readOnly = true)
    public boolean estaAtivo(Long id) {
        return obterOuFalhar(id).getEstado() == EstadoEvento.ATIVO;
    }

    // Calcula quantas vagas ainda existem no evento com base nos bilhetes vendidos
    @Transactional(readOnly = true)
    public int vagasDisponiveis(Long eventoId) {
        Evento evento = obterOuFalhar(eventoId);
        int vendidos = tipoBilheteRepository.findByEventoId(eventoId).stream()
                .mapToInt(TipoBilhete::getQuantidadeVendida)
                .sum();
        return Math.max(0, evento.getCapacidade() - vendidos);
    }

    // Verifica se o instante 'agora' está dentro da janela de validação (ex.: 2h antes até 6h depois)
    public boolean dentroDaJanela(Evento evento, LocalDateTime agora) {
        LocalDateTime inicioJanela = evento.getDataHora().minusHours(janelaAntesHoras);
        LocalDateTime fimJanela = evento.getDataHora().plusHours(janelaDepoisHoras);
        return !agora.isBefore(inicioJanela) && !agora.isAfter(fimJanela);
    }

    // Valida as regras comuns de criação/edição: viagem exige destino e data tem de ser futura
    private void validarDadosEvento(EventoRequest request) {
        if (request.tipo() == TipoEvento.VIAGEM
                && (request.destino() == null || request.destino().isBlank())) {
            throw new RegraNegocioException("Eventos do tipo VIAGEM exigem o preenchimento do destino.");
        }

        if (!request.dataHora().isAfter(LocalDateTime.now())) {
            throw new RegraNegocioException("A data e hora do evento devem ser no futuro.");
        }
    }

    // Impede alterações quando o evento já foi cancelado ou encerrado
    private void garantirEditavel(Evento evento) {
        if (evento.getEstado() == EstadoEvento.CANCELADO || evento.getEstado() == EstadoEvento.ENCERRADO) {
            throw new RegraNegocioException(
                    "Não é possível alterar um evento no estado " + evento.getEstado() + "."
            );
        }
    }

    private void aplicarDados(Evento evento, EventoRequest request) {
        evento.setTitulo(request.titulo().trim());
        evento.setDescricao(request.descricao());
        evento.setTipo(request.tipo());
        evento.setLocalOrigem(request.localOrigem().trim());
        evento.setDestino(request.destino() != null ? request.destino().trim() : null);
        evento.setDataHora(request.dataHora());
        evento.setCapacidade(request.capacidade());
    }
}
