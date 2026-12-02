-- Migração V2: cria a tabela de bilhetes emitidos (inclui versao para controlo optimista)

CREATE TABLE bilhete (
    id BIGSERIAL PRIMARY KEY,
    evento_id BIGINT NOT NULL REFERENCES evento(id),
    tipo_bilhete_id BIGINT NOT NULL REFERENCES tipo_bilhete(id),
    titular_nome VARCHAR(150) NOT NULL,
    titular_contacto VARCHAR(100),
    codigo_unico UUID NOT NULL UNIQUE,
    estado VARCHAR(12) NOT NULL DEFAULT 'EMITIDO', -- EMITIDO, VALIDADO ou CANCELADO
    versao BIGINT NOT NULL DEFAULT 0,
    criado_em TIMESTAMP NOT NULL DEFAULT now(),
    validado_em TIMESTAMP
);

CREATE INDEX idx_bilhete_evento ON bilhete(evento_id, estado);
