-- Etapa 20: WhatsApp (avisos e atendimento), um adicional contratado por condomínio.

-- O adicional fica no histórico da assinatura quando é contratado ou cancelado.
ALTER TABLE evento_assinatura DROP CONSTRAINT evento_assinatura_tipo_check;
ALTER TABLE evento_assinatura ADD CONSTRAINT evento_assinatura_tipo_check CHECK (tipo IN (
    'CLIENTE_NOVO', 'TROCA_DE_PLANO', 'MUDANCA_DE_SITUACAO', 'SUSPENSAO', 'REATIVACAO',
    'PRAZO_DO_TESTE', 'FIM_DO_TESTE', 'SUSPENSAO_POR_FALTA_DE_PAGAMENTO', 'REATIVACAO_APOS_PAGAMENTO',
    'ADICIONAL_CONTRATADO', 'ADICIONAL_CANCELADO'));

-- O WhatsApp passa a ser um canal das notificações, como o e-mail e o push.
ALTER TABLE entrega_de_notificacao DROP CONSTRAINT entrega_de_notificacao_canal_check;
ALTER TABLE entrega_de_notificacao ADD CONSTRAINT entrega_de_notificacao_canal_check
    CHECK (canal IN ('EMAIL', 'PUSH', 'WHATSAPP'));
ALTER TABLE preferencia_de_notificacao DROP CONSTRAINT preferencia_de_notificacao_canal_check;
ALTER TABLE preferencia_de_notificacao ADD CONSTRAINT preferencia_de_notificacao_canal_check
    CHECK (canal IN ('EMAIL', 'PUSH', 'WHATSAPP'));

-- As mensagens recebidas pelo WhatsApp, só para não responder duas vezes a mesma (a Meta reenvia o aviso se não
-- receber resposta a tempo). Guarda o id da mensagem e quando chegou; o texto não é guardado.
CREATE TABLE mensagem_recebida_whatsapp (
    id_da_mensagem  varchar(200)  PRIMARY KEY,
    recebida_em     timestamptz   NOT NULL DEFAULT now()
);

-- O atendimento acha quem escreveu pelo celular do cadastro.
CREATE INDEX ix_pessoa_telefone ON pessoa (telefone) WHERE telefone IS NOT NULL;
