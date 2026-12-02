package com.ticketpass.validacao;

import com.ticketpass.bilhete.Bilhete;
import com.ticketpass.bilhete.BilheteRepository;
import com.ticketpass.bilhete.EstadoBilhete;
import com.ticketpass.bilhete.TokenService;
import com.ticketpass.evento.Evento;
import com.ticketpass.evento.EventoService;
import io.jsonwebtoken.JwtException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Serviço central do MVP responsável por validar um bilhete na entrada do evento/viagem.
 * Segue a ordem: assinatura/expiração JWT -> existência -> evento ativo e janela ->
 * estado cancelado -> atualização atómica -> registo obrigatório no histórico.
 */
@Service
public class ValidacaoService {

    private final TokenService tokenService;
    private final BilheteRepository bilheteRepository;
    private final EventoService eventoService;
    private final HistoricoService historicoService;

    public ValidacaoService(
            TokenService tokenService,
            BilheteRepository bilheteRepository,
            EventoService eventoService,
            HistoricoService historicoService
    ) {
        this.tokenService = tokenService;
        this.bilheteRepository = bilheteRepository;
        this.eventoService = eventoService;
        this.historicoService = historicoService;
    }

    @Transactional
    public ValidacaoResponse validar(ValidacaoRequest request) {
        String validador = request.validador().trim();

        // 1. Verificar assinatura e expiração do token JWT
        TokenService.TokenPayload payload;
        try {
            payload = tokenService.validar(request.token());
        } catch (JwtException | IllegalArgumentException ex) {
            return recusar(null, null, ResultadoValidacao.INVALIDO,
                    "Token inválido ou expirado.", validador);
        }

        // 2. Procurar o bilhete na base de dados e confirmar o código único (jti)
        Optional<Bilhete> bilheteOpt = bilheteRepository.findById(payload.bilheteId());
        if (bilheteOpt.isEmpty() || !bilheteOpt.get().getCodigoUnico().equals(payload.codigoUnico())) {
            return recusar(null, null, ResultadoValidacao.INEXISTENTE,
                    "Bilhete não encontrado para o token informado.", validador);
        }

        Bilhete bilhete = bilheteOpt.get();
        Evento evento = bilhete.getEvento();
        Long bilheteId = bilhete.getId();
        Long eventoId = evento.getId();

        // 3. Verificar se o evento está ativo e dentro da janela de validação
        if (!eventoService.estaAtivo(eventoId)) {
            return recusar(bilheteId, eventoId, ResultadoValidacao.EVENTO_INACTIVO,
                    "O evento não está ativo.", validador);
        }

        LocalDateTime agora = LocalDateTime.now();
        if (!eventoService.dentroDaJanela(evento, agora)) {
            return recusar(bilheteId, eventoId, ResultadoValidacao.FORA_DE_JANELA,
                    "Fora da janela de validação do evento.", validador);
        }

        // 4. Rejeitar se o bilhete foi cancelado
        if (bilhete.getEstado() == EstadoBilhete.CANCELADO) {
            return recusar(bilheteId, eventoId, ResultadoValidacao.CANCELADO,
                    "Este bilhete foi cancelado.", validador);
        }

        // Lemos o titular e o tipo antes do UPDATE atómico (que limpa o contexto JPA)
        String titular = bilhete.getTitularNome();
        String tipoBilheteNome = bilhete.getTipoBilhete().getNome();

        // 5. Marcar como VALIDADO de forma atómica (só atualiza se ainda estiver EMITIDO)
        int linhasAfetadas = bilheteRepository.marcarComoValidadoSeEmitido(bilheteId, agora);
        if (linhasAfetadas == 0) {
            return recusar(bilheteId, eventoId, ResultadoValidacao.JA_UTILIZADO,
                    "Este bilhete já foi utilizado.", validador);
        }

        // 6. Registar sucesso no histórico e responder à porta
        historicoService.registar(bilheteId, eventoId, ResultadoValidacao.SUCESSO,
                "Entrada autorizada.", validador);

        return ValidacaoResponse.aceite(titular, tipoBilheteNome);
    }

    // Regista sempre a tentativa falhada no histórico antes de devolver a resposta de recusa
    private ValidacaoResponse recusar(
            Long bilheteId,
            Long eventoId,
            ResultadoValidacao resultado,
            String motivo,
            String validador
    ) {
        historicoService.registar(bilheteId, eventoId, resultado, motivo, validador);
        return ValidacaoResponse.recusado(resultado, motivo);
    }
}
