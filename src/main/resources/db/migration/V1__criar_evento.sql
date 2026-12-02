-- Migração V1: cria as tabelas base de eventos/viagens e os respetivos tipos de bilhete

CREATE TABLE evento (
    id BIGSERIAL PRIMARY KEY,
    titulo VARCHAR(150) NOT NULL,
    descricao TEXT,
    tipo VARCHAR(20) NOT NULL,              -- EVENTO ou VIAGEM
    local_origem VARCHAR(150) NOT NULL,
    destino VARCHAR(150),                   -- obrigatório apenas quando tipo = 'VIAGEM'
    data_hora TIMESTAMP NOT NULL,
    capacidade INTEGER NOT NULL,
    estado VARCHAR(20) NOT NULL DEFAULT 'ATIVO', -- ATIVO, CANCELADO ou ENCERRADO
    criado_em TIMESTAMP NOT NULL DEFAULT now(),
    atualizado_em TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE tipo_bilhete (
    id BIGSERIAL PRIMARY KEY,
    evento_id BIGINT NOT NULL REFERENCES evento(id),
    nome VARCHAR(80) NOT NULL,              -- ex: VIP, Normal, Executivo
    preco NUMERIC(10, 2) NOT NULL,
    quantidade_total INTEGER NOT NULL,
    quantidade_vendida INTEGER NOT NULL DEFAULT 0
);

CREATE INDEX idx_evento_tipo_estado ON evento(tipo, estado);
CREATE INDEX idx_tipo_bilhete_evento ON tipo_bilhete(evento_id);
