package br.com.condomix.comunicacao.aplicacao;

import br.com.condomix.acesso.DestinatariosDeNotificacoes;
import br.com.condomix.acesso.DestinatariosDeNotificacoes.Destinatario;
import br.com.condomix.comunicacao.whatsapp.DisponibilidadeDoWhatsApp;
import br.com.condomix.compartilhado.EnvioDeEmail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/** O que dá para ligar em Conta → Notificações, para a pessoa logada no condomínio atual. */
@Service
@Transactional(readOnly = true)
public class RecursosDasNotificacoes {

	private final EnvioDeEmail email;

	private final InscricoesPush push;

	private final DisponibilidadeDoWhatsApp whatsapp;

	private final DestinatariosDeNotificacoes destinatarios;

	public RecursosDasNotificacoes(EnvioDeEmail email, InscricoesPush push, DisponibilidadeDoWhatsApp whatsapp,
			DestinatariosDeNotificacoes destinatarios) {
		this.email = email;
		this.push = push;
		this.whatsapp = whatsapp;
		this.destinatarios = destinatarios;
	}

	/**
	 * @param emailLigado       o envio de e-mail está configurado nesta instalação
	 * @param aparelhoComPush   a pessoa já ligou o push em algum aparelho
	 * @param whatsappLigado    o condomínio usa o WhatsApp (adicional contratado)
	 * @param celularCadastrado a pessoa tem celular no cadastro deste condomínio (é para ele que o WhatsApp vai)
	 */
	public record Recursos(boolean emailLigado, boolean aparelhoComPush, boolean whatsappLigado, boolean celularCadastrado) {
	}

	public Recursos de(UUID usuarioId) {
		boolean celular = destinatarios.usuario(usuarioId).map(Destinatario::telefone).filter(t -> !t.isBlank()).isPresent();
		return new Recursos(email.disponivel(), push.temAparelho(usuarioId), whatsapp.noCondominioAtual(), celular);
	}

}
