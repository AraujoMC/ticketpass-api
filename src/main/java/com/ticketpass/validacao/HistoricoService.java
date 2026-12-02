package com.ticketpass.validacao;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Serviço responsável por gravar todas as tentativas de validação (sucessos e falhas).
 */
@Service
public class HistoricoService {

    private final ValidacaoHistoricoRepository historicoRepository;

    public HistoricoService(ValidacaoHistoricoRepository historicoRepository) {
        this.historicoRepository = historicoRepository;
    }

    @Transactional
    public ValidacaoHistorico registar(
            Long bilheteId,
            Long eventoId,
            ResultadoValidacao resultado,
            String motivo,
            String validador
    ) {
        ValidacaoHistorico registo = new ValidacaoHistorico();
        registo.setBilheteId(bilheteId);
        registo.setEventoId(eventoId);
        registo.setResultado(resultado);
        registo.setMotivo(motivo);
        registo.setValidador(validador);
        return historicoRepository.save(registo);
    }
}
