package com.ticketpass.validacao;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Repositório JPA para consultar e gravar o histórico de validações.
 */
public interface ValidacaoHistoricoRepository extends JpaRepository<ValidacaoHistorico, Long> {

    List<ValidacaoHistorico> findByEventoIdOrderByDataHoraDesc(Long eventoId);
}
