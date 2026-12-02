package com.ticketpass.bilhete;

import com.ticketpass.comum.RecursoNaoEncontradoException;
import com.ticketpass.comum.RegraNegocioException;
import com.ticketpass.evento.Evento;
import com.ticketpass.evento.EventoService;
import com.ticketpass.evento.TipoBilhete;
import com.ticketpass.evento.TipoBilheteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Serviço responsável pela emissão, consulta, geração de QR Code e cancelamento de bilhetes.
 */
@Service
public class BilheteService {

    private final BilheteRepository bilheteRepository;
    private final TipoBilheteRepository tipoBilheteRepository;
    private final EventoService eventoService;
    private final TokenService tokenService;
    private final QrCodeService qrCodeService;

    public BilheteService(
            BilheteRepository bilheteRepository,
            TipoBilheteRepository tipoBilheteRepository,
            EventoService eventoService,
            TokenService tokenService,
            QrCodeService qrCodeService
    ) {
        this.bilheteRepository = bilheteRepository;
        this.tipoBilheteRepository = tipoBilheteRepository;
        this.eventoService = eventoService;
        this.tokenService = tokenService;
        this.qrCodeService = qrCodeService;
    }

    // Emite um bilhete verificando estado do evento, vagas, pertença do tipo e stock
    @Transactional
    public BilheteResponse emitir(EmitirBilheteRequest request) {
        Evento evento = eventoService.obterOuFalhar(request.eventoId());

        if (!eventoService.estaAtivo(evento.getId())) {
            throw new RegraNegocioException("Não é possível emitir bilhetes para um evento inativo.");
        }

        if (eventoService.vagasDisponiveis(evento.getId()) <= 0) {
            throw new RegraNegocioException("Evento lotado: não existem vagas disponíveis.");
        }

        TipoBilhete tipoBilhete = tipoBilheteRepository
                .findByIdAndEventoId(request.tipoBilheteId(), evento.getId())
                .orElseThrow(() -> new RegraNegocioException("O tipo de bilhete informado não pertence a este evento."));

        if (tipoBilhete.getDisponivel() <= 0) {
            throw new RegraNegocioException("Stock esgotado para o tipo de bilhete '" + tipoBilhete.getNome() + "'.");
        }

        // Atualiza a contagem de vendidos no tipo de bilhete
        tipoBilhete.setQuantidadeVendida(tipoBilhete.getQuantidadeVendida() + 1);
        tipoBilheteRepository.save(tipoBilhete);

        // Cria e grava o bilhete com código único UUID (jti)
        Bilhete bilhete = new Bilhete();
        bilhete.setEvento(evento);
        bilhete.setTipoBilhete(tipoBilhete);
        bilhete.setTitularNome(request.titularNome().trim());
        bilhete.setTitularContacto(request.titularContacto());
        bilhete.setCodigoUnico(UUID.randomUUID());
        bilhete.setEstado(EstadoBilhete.EMITIDO);

        Bilhete salvo = bilheteRepository.save(bilhete);

        // Gera o token JWT já com o id gravado e o codigo_unico
        String token = tokenService.gerar(salvo);
        return BilheteResponse.de(salvo, token);
    }

    // Consulta um bilhete pelo id e devolve os seus dados com token
    @Transactional(readOnly = true)
    public BilheteResponse obterPorId(Long id) {
        Bilhete bilhete = obterOuFalhar(id);
        String token = tokenService.gerar(bilhete);
        return BilheteResponse.de(bilhete, token);
    }

    // Devolve dados completos do bilhete juntamente com o QR Code em Base64
    @Transactional(readOnly = true)
    public BilheteCompletoResponse obterCompleto(Long id) {
        Bilhete bilhete = obterOuFalhar(id);
        String token = tokenService.gerar(bilhete);
        String qrBase64 = qrCodeService.gerarBase64(token);
        return new BilheteCompletoResponse(BilheteResponse.de(bilhete, token), qrBase64);
    }

    // Gera a imagem PNG do QR Code para o token do bilhete
    @Transactional(readOnly = true)
    public byte[] gerarQrCode(Long id) {
        Bilhete bilhete = obterOuFalhar(id);
        if (bilhete.getEstado() == EstadoBilhete.CANCELADO) {
            throw new RegraNegocioException("Não é possível gerar QR Code para um bilhete cancelado.");
        }
        String token = tokenService.gerar(bilhete);
        return qrCodeService.gerarPng(token);
    }

    // Cancela um bilhete emitido, devolvendo a vaga ao stock do tipo de bilhete
    @Transactional
    public BilheteResponse cancelar(Long id) {
        Bilhete bilhete = obterOuFalhar(id);

        if (bilhete.getEstado() == EstadoBilhete.CANCELADO) {
            throw new RegraNegocioException("Este bilhete já se encontra cancelado.");
        }
        if (bilhete.getEstado() == EstadoBilhete.VALIDADO) {
            throw new RegraNegocioException("Um bilhete já validado não pode ser cancelado.");
        }

        bilhete.setEstado(EstadoBilhete.CANCELADO);

        // Liberta uma unidade no tipo de bilhete para manter as vagas consistentes
        TipoBilhete tipo = bilhete.getTipoBilhete();
        if (tipo.getQuantidadeVendida() > 0) {
            tipo.setQuantidadeVendida(tipo.getQuantidadeVendida() - 1);
            tipoBilheteRepository.save(tipo);
        }

        Bilhete salvo = bilheteRepository.save(bilhete);
        return BilheteResponse.de(salvo, null);
    }

    private Bilhete obterOuFalhar(Long id) {
        return bilheteRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Bilhete não encontrado com id: " + id));
    }
}
