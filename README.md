# condlar
Sistema de gestão de condomínios (SaaS)

## Requisitos
- Java 25
- Docker Desktop (rodando)

## Rodando localmente
Rode a classe `CondlarApplication` no IntelliJ (ou `./mvnw spring-boot:run`).
O Spring Boot sobe o PostgreSQL definido em `compose.yaml` automaticamente.

- API: http://localhost:8080
- Saúde: http://localhost:8080/actuator/health
- Swagger: http://localhost:8080/swagger-ui/index.html

### Logins de exemplo (perfil dev)
Criados na primeira execução. Senha: `condlar123`.
- `sindico@condlar.dev`: síndico profissional de 2 condomínios (mandato "a vencer" em um, "prorrogado" no outro)
- `morador@condlar.dev`: morador de 1 condomínio
- `admin@condlar.dev`: administrador da plataforma (rotas `/api/plataforma/**`)

### App (frontend)
Com a API rodando: `cd frontend && npm install && npm run dev` → http://localhost:5173.
Detalhes em [frontend/README.md](frontend/README.md).

### Teste completo pelo celular (de qualquer rede)
`./scripts/teste-local.sh` sobe tudo e publica num endereço https (Tailscale Funnel), com push no iPhone, e-mail,
boleto no sandbox do Asaas e WhatsApp. Passo a passo em [docs/teste-completo-local.md](docs/teste-completo-local.md).

## Banco (DBeaver)
| Campo | Valor |
|---|---|
| Host | localhost |
| Porta | 5432 |
| Banco | condlar |
| Usuário / senha | condlar / condlar |

### Recriar o banco de desenvolvimento
Apaga **todos** os dados locais (inclusive os arquivos enviados) e recria os dados de exemplo na próxima execução:
```bash
docker compose down -v && rm -rf dados/
```

## Testes
`./mvnw test` — usa Testcontainers (precisa do Docker rodando).
`ModularityTests` verifica que os módulos não acessam as partes internas uns dos outros.

## Documentação
Decisões de arquitetura e o registro de cada etapa estão em [docs/](docs/README.md).
