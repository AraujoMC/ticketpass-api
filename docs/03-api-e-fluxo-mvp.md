# Endpoints da API e Fluxo do MVP (Fases 1 a 3)

Com a aplicação a correr localmente, toda a documentação interactiva fica disponível em `http://localhost:8080/swagger-ui.html`.

---

## 1. Eventos (`/api/eventos`)

| Método | Caminho | Descrição |
|---|---|---|
| `POST` | `/api/eventos` | Cria um evento ou viagem (`VIAGEM` exige `destino`; `dataHora` deve ser futura) |
| `GET` | `/api/eventos` | Lista eventos paginados (`?tipo=EVENTO&estado=ATIVO&page=0&size=20`) |
| `GET` | `/api/eventos/{id}` | Detalhe do evento e vagas disponíveis |
| `PUT` | `/api/eventos/{id}` | Atualiza evento (proibido se `CANCELADO` ou `ENCERRADO`) |
| `PATCH` | `/api/eventos/{id}/cancelar` | Cancela um evento ativo |
| `POST` | `/api/eventos/{id}/tipos-bilhete` | Adiciona lote/tipo de bilhete sem exceder a capacidade |
| `GET` | `/api/eventos/{id}/tipos-bilhete` | Lista os tipos de bilhete e o stock disponível |

### Exemplo: criar evento e tipo de bilhete

```json
POST /api/eventos
{
  "titulo": "Festival TicketPass",
  "descricao": "Noite de abertura",
  "tipo": "EVENTO",
  "localOrigem": "Luanda",
  "destino": null,
  "dataHora": "2026-12-20T20:00:00",
  "capacidade": 200
}
```

```json
POST /api/eventos/1/tipos-bilhete
{
  "nome": "VIP",
  "preco": 5000.00,
  "quantidadeTotal": 50
}
```

---

## 2. Bilhetes, Token JWT e QR Code (`/api/bilhetes`)

| Método | Caminho | Descrição |
|---|---|---|
| `POST` | `/api/bilhetes` | Emite um bilhete, gera `codigoUnico` e devolve o token JWT HS256 |
| `GET` | `/api/bilhetes/{id}` | Consulta dados e token do bilhete |
| `GET` | `/api/bilhetes/{id}/qrcode` | Devolve a imagem `image/png` (300×300 px) com o token codificado |
| `GET` | `/api/bilhetes/{id}/completo` | Devolve JSON com os dados do bilhete + QR Code em Base64 |
| `PATCH` | `/api/bilhetes/{id}/cancelar` | Cancela um bilhete `EMITIDO` e devolve a vaga ao stock |

### Claims do JWT (`TokenService`)

- `sub`: ID do bilhete (`bilhete.id`)
- `evt`: ID do evento (`evento.id`)
- `jti`: código único (`bilhete.codigoUnico`)
- `exp`: `evento.dataHora + margemExpiracaoHoras` (padrão 6h)

---

## 3. Validação na Porta (`/api/validacoes`)

| Método | Caminho | Descrição |
|---|---|---|
| `POST` | `/api/validacoes` | Valida o token lido do QR Code e grava sempre no histórico |

### Ordem de verificação (`ValidacaoService`)

1. Assinatura e expiração do token JWT → falha devolve `INVALIDO`
2. Existência do bilhete e correspondência do `jti` → falha devolve `INEXISTENTE`
3. Evento ativo e dentro da janela (`-2h` a `+6h`) → falha devolve `EVENTO_INACTIVO` ou `FORA_DE_JANELA`
4. Estado `CANCELADO` → falha devolve `CANCELADO`
5. `UPDATE` atómico `WHERE id = :id AND estado = 'EMITIDO'` → se 0 linhas, devolve `JA_UTILIZADO`
6. Sucesso → devolve `SUCESSO` com `titular` e `tipo`

### Exemplo de pedido e respostas

```json
POST /api/validacoes
{
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "validador": "porta-1"
}
```

Resposta aceite:

```json
{
  "valido": true,
  "resultado": "SUCESSO",
  "mensagem": "Bilhete válido.",
  "titular": "Carlos Mendes",
  "tipo": "VIP"
}
```

Resposta na segunda tentativa com o mesmo bilhete:

```json
{
  "valido": false,
  "resultado": "JA_UTILIZADO",
  "mensagem": "Este bilhete já foi utilizado.",
  "titular": null,
  "tipo": null
}
```
