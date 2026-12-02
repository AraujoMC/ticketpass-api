# Plano de Trabalho Completo: TicketPass API

Cada passo indica o **responsável**: 🅰️ Araújo, 🅻 Lesliana, 🆅 Vassa, 👥 todos.

> **Estado actual do código neste repositório:** **Fases 0, 1, 2 e 3 (MVP) concluídas e testadas**. As **Fases 4, 5 e 6** estão documentadas abaixo como próximos passos.

---

## O que o sistema já faz ao chegar à Fase 3 (MVP)

Ao concluir a **Fase 3**, o sistema entrega o fluxo completo ponta a ponta de bilhética digital:

1. **Gestão de eventos e viagens (`/api/eventos`):** criar, listar com paginação e filtros (`tipo`, `estado`), consultar detalhe, atualizar, cancelar e configurar tipos de bilhete (`VIP`, `Normal`, etc.) garantindo destino obrigatório em `VIAGEM`, data futura, bloqueio de alterações em eventos cancelados/encerrados e soma de lotes dentro da capacidade.
2. **Emissão e cancelamento de bilhetes (`/api/bilhetes`):** emitir bilhetes apenas para eventos ativos com vagas e stock disponível, gerar `codigo_unico` (`UUID`), consultar detalhes e cancelar bilhetes ainda não validados (devolvendo a vaga ao stock).
3. **Token JWT e QR Code (`/api/bilhetes/{id}/qrcode` e `/completo`):** assinar tokens JWT (`HS256`) com `sub`, `evt`, `jti` e expiração (`data_hora + margem`), e gerar imagens QR Code PNG (`300×300`, correcção nível `M`) ou JSON com QR em Base64.
4. **Validação na porta e auditoria (`/api/validacoes`):** verificar assinatura e expiração do JWT, confirmar existência do bilhete e `jti`, validar estado ativo e janela horária do evento (`-2h` a `+6h`), rejeitar cancelados, marcar `VALIDADO` de forma atómica (`UPDATE ... WHERE id = :id AND estado = 'EMITIDO'`) para impedir reutilização e gravar **todas** as tentativas (sucessos e falhas) em `validacao_historico`.

---

## Fase 0: Preparação ✅

| # | Passo | Resp. |
|---|---|---|
| 0.1 | Instalar JDK 21, Maven, Docker, Git e IDE | 👥 |
| 0.2 | Gerar o projecto em start.spring.io: Web, Data JPA, Validation, PostgreSQL, Data Redis, Lombok, Flyway | 🅰️ |
| 0.3 | Adicionar ao `pom.xml`: `springdoc-openapi-starter-webmvc-ui`, `zxing core` + `javase`, `jjwt` | 🅻 |
| 0.4 | Criar o `docker-compose.yml` com PostgreSQL 16 e Redis 7 | 🆅 |
| 0.5 | Configurar o `application.yml` (datasource, Redis, Flyway, `ticketpass.token.secret` por variável de ambiente) | 🆅 |
| 0.6 | Criar os pacotes `evento`, `relatorio`, `bilhete`, `validacao`, `comum` | 👥 |
| 0.7 | Proteger a `main` no GitHub e combinar o fluxo: `feature/...` → Pull Request → revisão cruzada | 👥 |
| 0.8 | Escrever o `CONTRIBUINDO.md` (nomes de branches, formato dos commits) | 🅰️ |

**Pronto quando:** `docker compose up -d` funciona, a app arranca e o Swagger abre em `/swagger-ui.html`.

---

## Fase 1: Base do sistema ✅

### Evento e tipo de bilhete (🅰️, entregar primeiro)

1. Migração `V1__criar_evento.sql` com as tabelas `evento` e `tipo_bilhete`.
2. Entidades `Evento` e `TipoBilhete`, e enums `TipoEvento` e `EstadoEvento`.
3. `EventoRepository` com paginação e filtros.
4. DTOs (records): `EventoRequest`, `EventoResponse`, `TipoBilheteRequest` e `TipoBilheteResponse`.
5. `EventoService` com as regras:
   - `VIAGEM` exige destino
   - data futura
   - a soma dos tipos de bilhete não excede a capacidade
   - não editar eventos cancelados ou encerrados
6. `EventoController`: POST, GET (lista e detalhe), PUT, `PATCH /cancelar`, e `/tipos-bilhete`.
7. Testes: JUnit/Mockito no service e MockMvc no controller.

### Bilhete simples (🅻, começa quando o `Evento` estiver no `main`)

1. Migração `V2__criar_bilhete.sql` (`evento_id`, `tipo_bilhete_id`, `titular_nome`, `titular_contacto`, `codigo_unico`, `estado`, `versao`, `criado_em`, `validado_em`).
2. Entidade `Bilhete` (com `@Version`), enum `EstadoBilhete { EMITIDO, VALIDADO, CANCELADO }`, repositório e DTOs.
3. `BilheteService.emitir()`:
   - evento activo (`EventoService.estaAtivo`)
   - há vagas (`vagasDisponiveis`)
   - tipo de bilhete pertence ao evento e tem stock
   - gera o `codigo_unico` (`UUID.randomUUID()`)
4. `BilheteController`: `POST /api/bilhetes`, `GET /api/bilhetes/{id}`, `PATCH /api/bilhetes/{id}/cancelar`.
5. Testes: emissão com sucesso, evento lotado, evento cancelado e cancelamento duplo.

### Histórico (🆅)

1. Migração `V3__criar_validacao_historico.sql` (`id`, `bilhete_id` nullable, `evento_id` nullable, `resultado`, `motivo`, `validador`, `data_hora`).
2. Entidade `ValidacaoHistorico`, enum `ResultadoValidacao { SUCESSO, INVALIDO, INEXISTENTE, JA_UTILIZADO, CANCELADO, EVENTO_INACTIVO, FORA_DE_JANELA }`, repositório.
3. `HistoricoService.registar(...)`, que grava sempre, mesmo em falhas.

### Transversal (🅰️ + 🆅)

- `@RestControllerAdvice` único em `comum/` (`GlobalExceptionHandler`), com formato de erro padronizado: `timestamp`, `status`, `codigo`, `mensagem`.
- Exceções base em `comum/`: `RegraNegocioException`, `RecursoNaoEncontradoException`.

---

## Fase 2: Token e QR Code ✅ (🅻)

1. `TokenService` com JWT (HS256):
   - claims: `sub` = id do bilhete, `evt` = id do evento, `jti` = código único, `exp` = data do evento + margem
   - chave secreta lida da configuração (`application.yml`), nunca do código
   - métodos `gerar(Bilhete)` e `validar(String token)`
2. Gerar o token ao emitir o bilhete usando o `codigo_unico` como `jti`.
3. `QrCodeService` com ZXing (`QRCodeWriter` + `MatrixToImageWriter`), 300×300 px, correcção de erro nível M.
4. Endpoint `GET /api/bilhetes/{id}/qrcode` com `image/png`.
5. Endpoint completo `GET /api/bilhetes/{id}/completo` (dados + QR em Base64).
6. Testes: token válido verificado, token adulterado rejeitado, token expirado rejeitado e QR descodificado com ZXing `MultiFormatReader` devolve o token original.

---

## Fase 3: Validação completa, MVP ✅

### Janela de validação (🅰️)

1. Método `EventoService.dentroDaJanela(Evento, LocalDateTime agora)`: de 2h antes a 6h depois (configurável em `application.yml`).
2. Método `estaAtivo(Long id)`.

### Fluxo de validação (🆅)

1. Endpoint `POST /api/validacoes` com `{ "token": "...", "validador": "porta-1" }`.
2. `ValidacaoService.validar()` na ordem:
   1. `TokenService.validar` → falha: `INVALIDO`
   2. Procurar o bilhete → falha: `INEXISTENTE`
   3. Evento activo e dentro da janela → falha: `EVENTO_INACTIVO` / `FORA_DE_JANELA`
   4. Estado `CANCELADO` → rejeitar (`CANCELADO`)
   5. Marcar como validado de forma atómica (`UPDATE bilhete SET estado='VALIDADO', validado_em=now() WHERE id=:id AND estado='EMITIDO'`); se afectar 0 linhas: `JA_UTILIZADO`
   6. Registar **sempre** no histórico, mesmo em falha
3. Resposta clara para a porta (`valido`, `resultado`, `mensagem`, `titular`, `tipo`).
4. Testes: sucesso, segunda leitura falha, token falso, expirado, cancelado, fora da janela.

### Integração (👥)

- Teste ponta a ponta (`MvpFluxoIntegracaoTest`): criar evento → criar tipo de bilhete → emitir → gerar QR → validar → validar de novo (falha).

---

## Fase 4: Redis e concorrência ⬜ (🆅, com 🅻 e 🅰️ a apoiar)

1. 🆅 Configurar `StringRedisTemplate`.
2. 🆅 **Lock por bilhete:** `SET ticket:lock:{jti} 1 NX EX 10` antes de validar, e libertar no `finally`. Se o lock falhar, responder `VALIDACAO_EM_CURSO`.
3. 🆅 **Cache de usados:** após validar com sucesso, `SET ticket:used:{jti}`. Na validação, consultar primeiro o Redis e responder `JA_UTILIZADO` sem ir à base de dados.
4. 🆅 Rate limiting por validador (opcional): contador com `INCR` + `EXPIRE`.
5. 🅻 Garantir que, ao cancelar um bilhete, a chave de cache é limpa ou marcada.
6. 🅰️ `@Cacheable("eventos")` no `EventoService.obterOuFalhar`, com `@CacheEvict` ao actualizar ou cancelar.
7. 👥 **Teste de concorrência:** `ExecutorService` com 50 threads a validar o mesmo bilhete, e só **uma** pode ter sucesso (com Testcontainers PostgreSQL + Redis).

> A base de dados continua a ser a fonte de verdade. Se o Redis cair, o `UPDATE ... WHERE estado='EMITIDO'` continua a proteger contra reutilização.

---

## Fase 5: Relatórios e extras ⬜

### Relatórios (🅰️)

1. `GET /api/eventos/{id}/relatorio`: emitidos, validados, cancelados, não utilizados, taxa de presença (protegendo contra divisão por zero).
2. Query agregada com `COUNT(*) FILTER (WHERE ...)`.
3. Tentativas suspeitas: agregar `validacao_historico` por resultado.
4. `GET /api/eventos/{id}/validacoes`: histórico paginado com filtros `resultado`, `de`, `ate`.
5. Relatório por tipo de bilhete (emitidos e receita com `SUM(preco)`).
6. Exportação CSV (opcional): `GET /api/eventos/{id}/relatorio/export`.
7. Testes com Testcontainers e dados conhecidos.

### Segurança (🆅 lidera, 👥 aplica)

1. Spring Security com autenticação JWT para utilizadores (ou HTTP Basic no início).
2. Perfis:
   - `ADMIN`: tudo, incluindo relatórios e criar/editar eventos
   - `EMISSOR`: emitir e cancelar bilhetes, consultar eventos
   - `VALIDADOR`: só `POST /api/validacoes` e consultar eventos
3. Proteger endpoints com `@PreAuthorize`.
4. Testes de autorização: `401` sem login, `403` com perfil errado.

### Extras (🅻)

- Envio do bilhete (email ou link) com o QR.
- Reenvio de bilhete e segunda via, invalidando o token anterior se necessário.

---

## Fase 6: Fecho ⬜

| # | Passo | Resp. |
|---|---|---|
| 6.1 | Cobertura de 70%+ nos services (JaCoCo no Maven) | 👥 cada um no seu |
| 6.2 | Swagger completo: `@Operation`, `@ApiResponse` e exemplos de JSON | 👥 cada um nos seus endpoints |
| 6.3 | `Dockerfile` da API (multi-stage) e serviço `api` no `docker-compose.yml` | 🆅 |
| 6.4 | Revisão de segurança: chaves fora do repositório, logs sem dados sensíveis, `.gitignore` e `.env.example` | 🆅 |
| 6.5 | Diagrama do modelo de dados e cartões CRC (Evento, Relatório / Bilhete, Token / Validação, Histórico) | 👥 cada um o seu |
| 6.6 | Escrever os capítulos 2 e 3 em `docs/` | 👥 |
| 6.7 | Actualizar o README: tabela de fases ✅ e instruções finais de execução | 🅰️ |
| 6.8 | Ensaio da demonstração: criar evento → emitir → QR → validar → tentar reutilizar → mostrar relatório | 👥 |

---

## Quadro de dependências

```text
Araújo: Evento ─────────────┐
                            ▼
Lesliana:        Bilhete → Token/QR ─┐
                                     ▼
Vassa:   Histórico ──────────→ Validação → Redis
                                     │
Araújo:                              └──→ Relatórios
```

## Regras de equipa

- Daily de 10 minutos.
- Nenhum PR é aprovado sem teste e sem revisão de outra pessoa.
- Migrações Flyway nunca se editam depois do merge (cria uma nova `V__`).
- Um PR por funcionalidade, pequeno e frequente.
- Se um contrato muda (campo, enum, método), avisar os outros no mesmo dia.
