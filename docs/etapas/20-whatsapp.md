# Etapa 20 — WhatsApp: avisos e atendimento

- **Branch:** `feature/whatsapp` (criada a partir de `desenvolvimento`)
- **Concluída em:** 14/12/2026

## Objetivo

Levar o Condomix para o WhatsApp: os **avisos** (cobrança nova, vencendo, paga, reserva, documento novo...) passam a
chegar também por lá, e um **atendimento automático** responde às perguntas mais comuns dos moradores. É um
**adicional pago**, contratado por condomínio.

## Decisões (tomadas com você no início da etapa)

| Tema | Decisão |
|---|---|
| Escopo | **Avisos + atendimento básico** |
| O que o atendimento responde | **Meus débitos**, **2ª via e Pix**, **Minhas reservas** (só consulta) e **Documentos** |
| Quem pode usar | **Só quem contratar o adicional**: o administrador liga por condomínio, e o preço entra na fatura |
| Padrão dos avisos | **Ligados para quem tem celular**; cada um desliga em Conta → Notificações ou respondendo **SAIR** |
| Provedor | **API oficial da Meta (WhatsApp Cloud API)**, com um **WhatsApp simulado** para testar sem conta na Meta |

## Como funciona

### O adicional (painel do administrador)
- **Plataforma → Clientes → (cliente) → Adicionais**: o WhatsApp com o preço e **Contratar** / **Cancelar**. Fica no
  histórico da assinatura ("Contratou um adicional").
- O adicional é uma assinatura do plano `WHATSAPP`, ao lado do plano base. O **preço dele entra somado na fatura**,
  na periodicidade do plano base: a fatura vira "Completo + WhatsApp". O preço é definido em **Planos e preços**.
- Sem o adicional (ou com o condomínio suspenso), nada sai pelo WhatsApp e o atendimento não responde.

### Avisos pelo WhatsApp
- O WhatsApp é mais um **canal** das notificações (como o e-mail e o push), com as mesmas regras: novas tentativas se
  falhar, e cada pessoa escolhe por assunto em **Conta → Notificações** (a coluna aparece só no condomínio com o adicional).
- Vai para o **celular do cadastro da pessoa** (Moradores). Sem celular, a tela avisa: "peça ao síndico para
  cadastrar o seu celular".
- A Meta exige um **modelo de mensagem aprovado** para o Condomix começar a conversa. Os avisos usam um modelo só,
  com três variáveis (título, texto e link), e o rodapé com a instrução para parar.

### Atendimento (bot)
- Acha quem escreveu pelo **celular do cadastro**, em todos os condomínios com o adicional (aceita o número com ou sem
  o 9 depois do DDD, porque o WhatsApp às vezes manda sem). Só atende quem **tem acesso ao app**; quem está no
  cadastro sem login recebe "peça o convite ao síndico".
- Responde (por número ou palavra):

| Mensagem | Resposta |
|---|---|
| qualquer outra (ex.: "oi") | O menu: 1 – Meus débitos, 2 – 2ª via e Pix, 3 – Minhas reservas, 4 – Documentos |
| **1** ou "débitos" | O que está em aberto, com o valor atualizado e o vencimento |
| **2**, "2ª via", "boleto" ou "pix" | Para cada cobrança (as 3 mais antigas): uma mensagem com a linha digitável e o PDF, e outra **só com o Pix copia e cola**, para copiar com um toque |
| **3** ou "reservas" | As próximas reservas das unidades (reservar continua no app) |
| **4** ou "documentos" | Os documentos recentes, com códigos D1, D2...; responder **D1** manda o arquivo |
| **SAIR** / **VOLTAR** | Desliga / liga os avisos pelo WhatsApp (o atendimento continua) |

- Quem tem unidade em mais de um condomínio recebe a resposta separada por condomínio.
- Não guarda a conversa: cada mensagem é respondida sozinha. Para não responder duas vezes (a Meta reenvia o aviso
  quando não recebe resposta a tempo), guarda só o **id** da mensagem, não o texto.

### Segurança
- O webhook (`/api/avisos/whatsapp`) é aberto, como o do gateway: **confere a assinatura** de cada aviso com o segredo
  do app na Meta (`X-Hub-Signature-256`). Sem assinatura válida, nada é atendido.
- Para ligar o webhook, a Meta confere um **token combinado** (`hub.verify_token`).

## Arquitetura (SOLID)
- **`MensageiroWhatsApp`** (D, L): `MensageiroDaMeta` (API oficial) e `MensageiroSimulado` (testes). Só um existe,
  conforme `condomix.whatsapp.provedor`. O **teste de contrato** `MensageiroWhatsAppContrato` roda contra os dois.
- **`CanalWhatsApp`** é mais uma implementação de `CanalDeNotificacao` (O) e passa no contrato dos canais.
- **`AssuntoDoAtendimento`** (O): cada assunto (débitos, 2ª via, reservas, documentos, SAIR) é uma classe; um assunto
  novo é uma classe nova.
- **Portas pequenas** entre módulos (I): `ContatosPorTelefone` (acesso), `DebitosParaAtendimento` (financeiro),
  `ReservasParaAtendimento` (reservas), `DocumentosParaAtendimento` (documentos), `ModulosContratados` e
  `AdicionaisDoCondominio` (plataforma).

## Configuração de produção

| Variável | Para quê |
|---|---|
| `CONDOMIX_WHATSAPP_PROVEDOR` | `meta` para ligar (padrão: `desligado`) |
| `CONDOMIX_WHATSAPP_NUMERO_ID` | O id do número do Condomix na Meta (Phone number ID) |
| `CONDOMIX_WHATSAPP_TOKEN` | O token de acesso permanente (**segredo**) |
| `CONDOMIX_WHATSAPP_SEGREDO_DO_APP` | O segredo do app na Meta: confere a assinatura do webhook (**segredo**) |
| `CONDOMIX_WHATSAPP_TOKEN_DE_VERIFICACAO` | O texto combinado ao ligar o webhook na Meta |
| `CONDOMIX_WHATSAPP_MODELO_DO_AVISO` | O nome do modelo aprovado (padrão: `aviso_condomix`) |

### O que fazer na Meta antes de ligar
1. Conta no **Meta Business** e um app com o produto **WhatsApp**; um **número de telefone exclusivo** para o Condomix.
2. Criar o **modelo** `aviso_condomix`, categoria **Utilidade**, idioma **Português (BR)**:
   - Corpo (a Meta recusa modelo que **começa ou termina com variável**):
     ```text
     Aviso do Condomix: *{{1}}*
     {{2}}
     Veja os detalhes no app: {{3}}
     Qualquer dúvida, responda esta mensagem.
     ```
   - Rodapé: `Para não receber mais avisos por aqui, responda SAIR.`
3. **Webhook**: endereço `https://<api>/api/avisos/whatsapp`, o token de verificação combinado e a assinatura do campo
   `messages`.
4. Custos: a Meta cobra **por mensagem de modelo** (os avisos, categoria utilidade). As respostas do atendimento,
   dentro de 24 horas da mensagem da pessoa, não usam modelo.

## Como verificar

```bash
./mvnw test                  # backend: WhatsAppTests (adicional e fatura, avisos, atendimento, SAIR, quem não é atendido,
                             # isolamento entre condomínios), contratos do mensageiro e do canal, webhook
cd frontend && npm test      # frontend: 53 testes (coluna do WhatsApp nas preferências)
```

### Verificado no navegador (desenvolvimento, WhatsApp simulado)
1. **Administrador:** contratou o WhatsApp no Residencial Exemplo (Plataforma → Clientes → Adicionais).
2. **Plataforma → Suporte → WhatsApp simulado**, escrevendo como o celular da Ana Moradora (cadastrado no banco local):
   "Oi" respondeu o menu ("Olá, Ana! Este é o atendimento do Condomix do Residencial Exemplo"); "1" listou a taxa
   condominial de 12/2026 com o valor atualizado; "4" listou os documentos com D1 e D2.
3. **Ana (celular):** Conta → Notificações mostrou a coluna WhatsApp.

## Pendências
- **Conta na Meta, número e modelo aprovado** para ligar de verdade (ver acima), com a API em https.
- **Reservar pelo WhatsApp** e outros assuntos (avisos da gestão, falar com o síndico), se quiser.
- O síndico ainda não vê, na tela dele, que o condomínio tem o adicional além do nome do plano ("Completo + WhatsApp").
