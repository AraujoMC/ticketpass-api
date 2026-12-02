# Arquitectura e Pacotes (Fases 0 a 3)

A aplicação segue uma estrutura simples por módulo de negócio dentro do pacote raiz `com.ticketpass`. Não existem camadas artificiais nem abstrações desnecessárias: cada módulo junta entidade, repositório, DTOs, serviço e controller.

## Organização dos pacotes

```text
src/main/java/com/ticketpass/
├─ TicketpassApiApplication.java   # Ponto de entrada Spring Boot + metadados OpenAPI
├─ comum/                          # Tratamento global de erros e exceções base
│  ├─ ErroResponse.java
│  ├─ GlobalExceptionHandler.java
│  ├─ RecursoNaoEncontradoException.java
│  └─ RegraNegocioException.java
├─ evento/                         # Catálogo de eventos/viagens e tipos de bilhete
│  ├─ EstadoEvento.java
│  ├─ Evento.java
│  ├─ EventoController.java
│  ├─ EventoRepository.java
│  ├─ EventoRequest.java
│  ├─ EventoResponse.java
│  ├─ EventoService.java
│  ├─ TipoBilhete.java
│  ├─ TipoBilheteRepository.java
│  ├─ TipoBilheteRequest.java
│  ├─ TipoBilheteResponse.java
│  └─ TipoEvento.java
├─ bilhete/                        # Emissão, cancelamento, JWT e QR Code
│  ├─ Bilhete.java
│  ├─ BilheteCompletoResponse.java
│  ├─ BilheteController.java
│  ├─ BilheteRepository.java
│  ├─ BilheteResponse.java
│  ├─ BilheteService.java
│  ├─ EmitirBilheteRequest.java
│  ├─ EstadoBilhete.java
│  ├─ QrCodeService.java
│  └─ TokenService.java
├─ validacao/                      # Leitura na porta e histórico de auditoria
│  ├─ HistoricoService.java
│  ├─ ResultadoValidacao.java
│  ├─ ValidacaoController.java
│  ├─ ValidacaoHistorico.java
│  ├─ ValidacaoHistoricoRepository.java
│  ├─ ValidacaoRequest.java
│  ├─ ValidacaoResponse.java
│  └─ ValidacaoService.java
└─ relatorio/                      # Reservado para a Fase 5 (relatórios e estatísticas)
```

## Configuração (`application.yml`)

As configurações sensíveis ou variáveis por ambiente estão em [`application.yml`](../src/main/resources/application.yml):

- **Base de dados:** `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (PostgreSQL 16 via `docker-compose.yml`).
- **Migrações:** `spring.flyway.enabled=true` + `spring.jpa.hibernate.ddl-auto=validate` — o Flyway cria e versiona as tabelas; o Hibernate apenas valida o esquema.
- **Token JWT:** `ticketpass.token.secret` (lido de `TICKETPASS_TOKEN_SECRET`) e `ticketpass.token.margem-expiracao-horas` (padrão `6` horas após o evento).
- **Janela de validação:** `ticketpass.validacao.janela-antes-horas` (`2`) e `janela-depois-horas` (`6`).
- **Swagger UI:** acessível em `/swagger-ui.html`.

## Formato padronizado de erros

Qualquer exceção de domínio ou erro de validação devolve o mesmo formato JSON (`ErroResponse`):

```json
{
  "timestamp": "2026-12-03T10:15:30",
  "status": 422,
  "codigo": "REGRA_NEGOCIO",
  "mensagem": "Evento lotado: não existem vagas disponíveis."
}
```
