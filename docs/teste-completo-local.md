# Teste completo local (Mac + iPhone, de qualquer rede)

O Condomix roda no seu Mac e fica acessível por um **endereço https público** (Tailscale Funnel), sem servidor e sem custo.
Assim dá para testar tudo de verdade: o app no iPhone (com push), e-mails que chegam na caixa, boleto e Pix no sandbox do
Asaas e o WhatsApp com o número de teste da Meta. O que é feito no celular aparece na hora no computador (mesma API e
mesmo banco).

**Limites:** só fica no ar com o Mac ligado e acordado (tampa aberta) e com o script rodando. Para um ambiente que fique
sempre no ar, o caminho é um servidor (homologação).

## Uma vez só: preparar

1. **Docker Desktop** instalado e aberto.
2. **Tailscale** (grátis):
   ```bash
   brew install --cask tailscale-app
   ```
   Abra o app, clique no ícone na barra de menus → **Log in…** e entre com Google, Apple ou GitHub.
   Na primeira vez que o Funnel for ligado, o Terminal mostra um link `https://login.tailscale.com/...`: abra e clique em
   **Enable** (liga o https e o Funnel na sua conta). O endereço fica fixo, algo como
   `https://nome-do-mac.tailXXXX.ts.net`.
3. **Arquivo de configuração** (fica só no seu Mac; o nome está no `.gitignore`):
   ```bash
   cp teste-local.env.exemplo teste-local.env
   ```
   Troque `https://SEU-MAC.SUA-REDE.ts.net` pelo seu endereço do Funnel. Os segredos (e-mail, WhatsApp) são preenchidos
   **no editor**, nunca no chat nem no git. Para continuar com os e-mails no Mailpit, apague as linhas `SPRING_MAIL_*`.

## Todo dia: subir e derrubar

```bash
./scripts/teste-local.sh
```

O script confere o Docker, o Tailscale e as portas, sobe o banco, a API (com o `teste-local.env`), o site pronto (com o
service worker do push) e o Funnel, e mantém o Mac acordado. Os logs ficam em `dados/logs/`.
**Control + C** tira tudo do ar de uma vez.

> O site servido é uma "foto" do código: depois de mudar o frontend, pare e rode o script de novo (ele monta o site).

## No iPhone

1. Abra o endereço no **Safari** e entre (ex.: `morador@condomix.dev`).
2. **Compartilhar** → **Adicionar à Tela de Início** → **Adicionar**. Abra pelo ícone novo (tela cheia, como app).
3. **Conta** → **Notificações** → **Ligar o push neste aparelho** → **Permitir**.
4. Teste: no computador, como síndico **do mesmo condomínio**, publique um documento em **Documentos**. A notificação
   chega em 15 a 30 segundos (as entregas saem em lotes).

## E-mail de verdade (Brevo, grátis até 300 por dia)

1. Conta em **brevo.com**.
2. Remetente: **seu nome** (canto superior direito) → **Senders, Domains & Dedicated IPs** → **Senders** → **Add sender**,
   e confirme o e-mail.
3. SMTP: **seu nome** → **SMTP & API** → aba **SMTP**: copie o **Login** e gere uma **SMTP key**.
4. No `teste-local.env`: `SPRING_MAIL_USERNAME` (login), `SPRING_MAIL_PASSWORD` (chave) e
   `CONDOMIX_EMAIL_REMETENTE=Condomix <seu-email-confirmado>`.
5. Teste: **Gestão → Moradores** → ícone **Convidar para o app** numa pessoa, com o seu e-mail. Com Gmail, use um apelido
   (`voce+ana@gmail.com`): chega na sua caixa e conta como outro endereço.

## Boleto e Pix (sandbox do Asaas, sem dinheiro de verdade)

1. Conta em **sandbox.asaas.com** (é separada da conta normal).
2. Chave: **ícone do usuário** (canto superior direito) → **Integrações** → **Chaves de API** → gerar. Só pelo navegador
   do computador, e depois do cadastro da conta concluído.
3. Para vir também o Pix: menu **Pix** → **Minhas chaves** → cadastrar uma chave **aleatória**.
4. No Condomix, como `admin@condomix.dev`: **Clientes** → o condomínio → **Boleto e Pix** → **Trocar a chave** →
   Gateway **Asaas**, Ambiente **Sandbox**, cole a chave → **Conferir e ligar**.
5. O painel mostra **uma vez** o endereço e o token do webhook. No Asaas: **ícone do usuário** → **Integrações** →
   **Webhooks** → adicionar, com a URL, o token e os eventos de **cobranças**.
6. Teste: o responsável pela unidade precisa de **CPF** (**Gestão → Moradores** → clique no nome). **Gestão → Cobranças** →
   **Cobrança avulsa** (mínimo R$ 5,00). No Asaas, abra a cobrança → **Confirmar recebimento em dinheiro**. Em segundos ela
   aparece paga no Condomix, entra no **Caixa** e o morador recebe o aviso.

## WhatsApp de verdade (número de teste da Meta)

O número de teste é grátis e conversa com até 5 celulares cadastrados.

**Parte 1: app e dados**
1. **developers.facebook.com** → **Meus apps** → **Criar app** → caso de uso **Conectar-se com clientes pelo WhatsApp**.
   Pede um portfólio empresarial (Business); conta do Facebook nova pode ter que esperar para criar um.
2. **WhatsApp** → **Configuração da API**: **Gerar token de acesso** (vale 24 horas), copie a **Identificação do número de
   telefone** e, em **Para**, cadastre o seu celular (confirma por código).
3. **Configurações do app** → **Básico** → **Chave secreta do aplicativo**.
4. No `teste-local.env`: `CONDOMIX_WHATSAPP_NUMERO_ID`, `CONDOMIX_WHATSAPP_TOKEN`, `CONDOMIX_WHATSAPP_SEGREDO_DO_APP`, um
   texto aleatório em `CONDOMIX_WHATSAPP_TOKEN_DE_VERIFICACAO` e `CONDOMIX_WHATSAPP_PROVEDOR=meta`. Suba o script de novo.

**Parte 2: webhook, celular e modelo**
1. **WhatsApp** → **Configuração** → **Webhook** → **Editar**: URL `https://<seu endereço>/api/avisos/whatsapp` e o token de
   verificação do arquivo → **Verificar e salvar** (a API precisa estar no ar). Em **Campos do webhook**, assine **messages**.
2. No Condomix: o condomínio precisa do adicional **WhatsApp** (admin → **Clientes** → o condomínio → **Adicionais**) e a
   pessoa precisa do **seu celular** no cadastro (**Gestão → Moradores** → clique no nome).
3. Atendimento: mande "oi" do seu WhatsApp para o número de teste. O bot responde com o menu.
4. Avisos: crie o modelo `aviso_condomix` (texto em [etapa 20](etapas/20-whatsapp.md)) e espere a aprovação da Meta.
   Sem ele, o atendimento funciona, mas os avisos pelo WhatsApp não saem.

## Cuidados

- **O endereço é público:** qualquer um com o link vê a tela de login, e as contas de exemplo usam a senha
  `condomix123`. Passe o link só a quem vai testar e derrube (Control + C) quando não estiver testando.
- **E-mails e WhatsApp saem de verdade:** cadastre só pessoas que sabem que estão testando.
- **Segredos** só no `teste-local.env`: nunca no chat, no git ou em print.

## Problemas comuns

| Sintoma | Causa e solução |
|---|---|
| O endereço não abre logo depois de ligar o Funnel | Na primeira vez, o certificado e o DNS levam alguns minutos |
| Erro 502 pelo endereço público | O site não está rodando em `127.0.0.1:4173` (veja `dados/logs/site.log`) |
| Push não chega | O síndico publicou em **outro condomínio**; ou o push não foi ligado em **Conta → Notificações** no app instalado |
| Boleto fica pendente "Falta o CPF" | O CPF foi posto em outra pessoa: tem que ser no **responsável pela unidade** |
| Túnel da Cloudflare (`trycloudflare.com`) não abre | O túnel gratuito sem conta não tem garantia; em 16/12/2026 os endereços não foram publicados. Use o Funnel |
