# Pendências e estado atual

O que está em andamento, o que já foi testado e o que ficou para depois, juntando as pendências de todas as etapas.
Serve para retomar o trabalho em outra conversa, outra conta ou outro computador. Atualizado em 26/12/2026.

## Em andamento: WhatsApp de verdade (número de teste da Meta)

O código está pronto (etapa 20) e o teste local roda com o WhatsApp **simulado**. Para ligar o de verdade, siga
[teste-completo-local.md → WhatsApp de verdade](teste-completo-local.md#whatsapp-de-verdade-número-de-teste-da-meta).

- [ ] **Portfólio empresarial na Meta.** A conta do Facebook era nova, e a Meta pediu para esperar antes de criar
  o portfólio.
- [ ] **Parte 1:** criar o app na Meta ("Conectar-se com clientes pelo WhatsApp"). No `teste-local.env`, preencher
  `CONDLAR_WHATSAPP_NUMERO_ID`, `CONDLAR_WHATSAPP_TOKEN` e `CONDLAR_WHATSAPP_SEGREDO_DO_APP`, trocar
  `CONDLAR_WHATSAPP_PROVEDOR` para `meta` e subir tudo de novo (`./scripts/teste-local.sh`).
- [ ] **Parte 2:**
  - Ligar o webhook em `https://macbook-air-de-leonardo.tail1cb256.ts.net/api/avisos/whatsapp`, com o token de
    verificação que já está no `teste-local.env` e o campo `messages`.
  - Colocar o celular de verdade na ficha da Ana Moradora (Gestão → Moradores).
  - Criar o modelo `aviso_condlar` com o texto da [etapa 20](etapas/20-whatsapp.md).
  - O adicional WhatsApp já está contratado para o Residencial Exemplo.
- O token temporário da Meta dura 24 horas. Para uso contínuo, gere um token permanente (usuário do sistema).

## Já testado de ponta a ponta (dez/2026, pelo teste completo local)

- [x] PWA no iPhone, instalado na Tela de Início, com **push** chegando (documento publicado).
- [x] **E-mail de verdade** pelo Brevo (convite).
- [x] **Boleto no sandbox do Asaas**: emitido, pago como "recebimento em dinheiro" e **baixado sozinho** pelo webhook.
  O Pix saiu vazio porque a conta sandbox não tem chave Pix cadastrada.

## O ambiente local (fora do git)

Nada disto vai para o GitHub. Num computador novo, é preciso refazer ou copiar.

- **`teste-local.env`** (na raiz, fora do git): endereço do Funnel, SMTP do Brevo e variáveis do WhatsApp. Tem
  segredos: guarde uma cópia num cofre de senhas. O modelo sem segredos é o `teste-local.env.exemplo`.
- **Banco de dev** (volume do Docker `condomix_postgres-data`; o nome vem da pasta do projeto). Ajustes feitos à mão
  para os testes:
  - O mandato de síndico vigente do Residencial Exemplo (15/12/2026 a 14/12/2028) é da pessoa do login
    `sindico@condlar.dev`.
  - CPF na Ana Moradora (exigido para emitir boleto pelo Asaas) e telefone 5511988887777.
  - Residencial Exemplo ligado ao sandbox do Asaas, com o webhook cadastrado.
  - Para levar o banco a outro computador: `docker exec condlar-postgres pg_dump -U condlar condlar > condlar.sql`.
- **`dados/arquivos`**: documentos enviados pelo app nos testes.
- **Tailscale Funnel** no Mac, com endereço fixo `https://macbook-air-de-leonardo.tail1cb256.ts.net`.

## Para depois

### Publicar (homologação e produção)
- API no ar em https (homologação e produção), para o app publicado e a revisão das lojas.
- Ao preparar os ambientes: cuidados com a `CONDLAR_COFRE_CHAVE` (ver o `CLAUDE.md`, seção "Deploy").
- Trocar as senhas fracas de desenvolvimento antes de qualquer ambiente público.
- Revisão jurídica da política de privacidade.

### App nativo ([etapa 19](etapas/19-app-nativo.md))
- Conta paga da Apple (US$ 99/ano) e Google Play (US$ 25), para o TestFlight e as lojas.
- Push nativo (Firebase), como mais um `CanalDeNotificacao`.
- Links universais (`https://app.condlar.com.br/...` abrindo direto no app): exigem a conta paga e o site publicado.
- Login de demonstração para os revisores, capturas de tela e textos das lojas.
- Testar no Android (precisa do Android Studio) e o PDF do boleto no app, com o gateway ligado.

### Financeiro e gateway ([15](etapas/15-boletos-pix.md), [16](etapas/16-assinatura-pelo-gateway.md))
- Aviso de pagamento em duplicidade na tela (hoje só fica no log do servidor).
- Nota fiscal (NFS-e) de cada fatura da assinatura: o Asaas emite, mas ainda não está ligado.
- A fatura da assinatura cobra só o plano base. Os adicionais (ex.: WhatsApp) entram quando forem contratáveis.
- Cadastrar uma chave Pix na conta sandbox do Asaas para testar o Pix.

### Notificações e WhatsApp ([18](etapas/18-notificacoes.md), [20](etapas/20-whatsapp.md))
- Notificações para o administrador da plataforma (fatura com problema, pagamento em duplicidade).
- Resumo por e-mail (um por dia) e horário de silêncio para o push.
- Reservar pelo WhatsApp e outros assuntos (avisos da gestão, falar com o síndico).
- O síndico ainda não vê na tela que o condomínio tem o adicional, além do nome do plano ("Completo + WhatsApp").

### Reservas ([etapa 17](etapas/17-reservas.md))
- Separar por plano (reservas só no Completo).
- Horário que vira a noite (ex.: 20h às 2h) e bloqueio de datas pela gestão.
- Aprovação do síndico por espaço, lista de convidados e termo de uso.

### Telas ([19.1](etapas/19.1-ajustes-de-telas.md), [19.2](etapas/19.2-acoes-em-icones.md))
- Paginação de 10/20/50/todas em outras listas (Moradores, Unidades, Caixa).
- Ações em ícone nas outras tabelas (Caixa, Moradores, Unidades, Espaços).
- Conferir a faixa do modo suporte no iPhone.

### Mais de um servidor
- Os processadores de boletos e faturas, a entrega de notificações e os lembretes supõem uma instância só. Para
  várias: trava no banco (`FOR UPDATE SKIP LOCKED`) e, depois, RabbitMQ.

### Futuro, sem data
- Assembleias online (convocação, pauta, votação e ata).
