# Como trabalhamos em equipa (TicketPass API)

## Fluxo de branches

| Branch | Dono | Para quê |
|---|---|---|
| `main` | todos | Código estável e testado. Ninguém faz commit directo aqui. |
| `feature/<modulo>-<tarefa>` | qualquer membro | Novas funcionalidades (ex.: `feature/evento-crud`, `feature/validacao-fluxo`). |

## Passo a passo no Git

```bash
# 1. Actualizar a branch principal antes de começar
git checkout main
git pull

# 2. Criar uma branch curta para a tua tarefa
git checkout -b feature/evento-crud

# 3. Trabalhar, correr os testes e fazer commits pequenos
./mvnw test
git add .
git commit -m "Evento: adicionar validação de destino para viagens"
git push -u origin feature/evento-crud
```

## Pull Request e revisão cruzada

1. Abrir um **Pull Request** de `feature/...` para `main`.
2. Garantir que todos os testes passam (`./mvnw test`).
3. Pelo menos **outra pessoa da equipa** revê e aprova antes do merge.

## Formato das mensagens de commit

Usar mensagens curtas, no presente, começando pelo módulo:

- `Evento: validar data futura na criação`
- `Bilhete: implementar emissão com controlo de stock`
- `Token: gerar JWT HS256 e QR Code PNG`
- `Validação: registar todas as tentativas no histórico`

## Regras importantes

- Nunca enviar senhas, chaves JWT ou ficheiros `.env` para o GitHub.
- Nunca editar uma migração Flyway já integrada na `main` (criar sempre uma nova `V__`).
- Se um contrato (DTO, enum, endpoint) mudar, avisar a equipa no mesmo dia.
