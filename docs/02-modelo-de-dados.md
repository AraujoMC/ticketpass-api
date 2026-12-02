# Modelo de Dados e Migrações Flyway

O esquema da base de dados é gerido exclusivamente pelo Flyway em `src/main/resources/db/migration/`.

## Diagrama Entidade-Relacionamento

```mermaid
erDiagram
    EVENTO ||--o{ TIPO_BILHETE : possui
    EVENTO ||--o{ BILHETE : gera
    TIPO_BILHETE ||--o{ BILHETE : classifica
    BILHETE ||--o{ VALIDACAO_HISTORICO : regista
    EVENTO ||--o{ VALIDACAO_HISTORICO : audita

    EVENTO {
        bigint id PK
        varchar titulo
        text descricao
        varchar tipo
        varchar local_origem
        varchar destino
        timestamp data_hora
        int capacidade
        varchar estado
    }

    TIPO_BILHETE {
        bigint id PK
        bigint evento_id FK
        varchar nome
        numeric preco
        int quantidade_total
        int quantidade_vendida
    }

    BILHETE {
        bigint id PK
        bigint evento_id FK
        bigint tipo_bilhete_id FK
        varchar titular_nome
        varchar titular_contacto
        uuid codigo_unico UK
        varchar estado
        bigint versao
        timestamp criado_em
        timestamp validado_em
    }

    VALIDACAO_HISTORICO {
        bigint id PK
        bigint bilhete_id FK
        bigint evento_id FK
        varchar resultado
        varchar motivo
        varchar validador
        timestamp data_hora
    }
```

## Migrações aplicadas

1. **`V1__criar_evento.sql`**
   - Cria `evento` (`tipo`: `EVENTO` ou `VIAGEM`; `estado`: `ATIVO`, `CANCELADO` ou `ENCERRADO`).
   - Cria `tipo_bilhete` ligado a `evento` com controlo de `quantidade_total` e `quantidade_vendida`.
2. **`V2__criar_bilhete.sql`**
   - Cria `bilhete` com `codigo_unico` (`UUID` único usado no `jti` do JWT), `estado` (`EMITIDO`, `VALIDADO`, `CANCELADO`), `versao` (`@Version`) e índice `(evento_id, estado)`.
3. **`V3__criar_validacao_historico.sql`**
   - Cria `validacao_historico` com `bilhete_id` e `evento_id` opcionais (nulos quando um token inválido/inexistente é lido na porta).

## Ciclo de vida do Bilhete

```mermaid
stateDiagram-v2
    [*] --> EMITIDO : POST /api/bilhetes
    EMITIDO --> VALIDADO : POST /api/validacoes (UPDATE atómico)
    EMITIDO --> CANCELADO : PATCH /api/bilhetes/{id}/cancelar
```
