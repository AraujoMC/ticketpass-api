-- Migração V3: cria a tabela de histórico de validações (regista sucessos e falhas)

CREATE TABLE validacao_historico (
    id BIGSERIAL PRIMARY KEY,
    bilhete_id BIGINT REFERENCES bilhete(id), -- pode ser nulo se o token for inválido ou inexistente
    evento_id BIGINT REFERENCES evento(id),   -- pode ser nulo se não for possível identificar o evento
    resultado VARCHAR(30) NOT NULL,           -- SUCESSO, INVALIDO, INEXISTENTE, JA_UTILIZADO, CANCELADO, EVENTO_INACTIVO, FORA_DE_JANELA
    motivo VARCHAR(255),
    validador VARCHAR(100) NOT NULL,          -- identificador da porta/leitor (ex: porta-1)
    data_hora TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX idx_validacao_evento_data ON validacao_historico(evento_id, data_hora);
