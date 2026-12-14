package br.com.condomix.comunicacao.canais;

import br.com.condomix.acesso.DestinatariosDeNotificacoes.Destinatario;
import br.com.condomix.comunicacao.aplicacao.PropriedadesDasNotificacoes;
import br.com.condomix.comunicacao.dominio.Canal;
import br.com.condomix.comunicacao.whatsapp.MensageiroWhatsApp;
import br.com.condomix.comunicacao.whatsapp.DisponibilidadeDoWhatsApp;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * Avisos pelo WhatsApp. Disponível só com o WhatsApp ligado nesta instalação e no condomínio que contratou o
 * adicional. Sem celular no cadastro da pessoa, não há para onde entregar (não é falha).
 */
@Component
class CanalWhatsApp implements CanalDeNotificacao {

	private final ObjectProvider<MensageiroWhatsApp> mensageiro;

	private final DisponibilidadeDoWhatsApp disponibilidade;

	private final PropriedadesDasNotificacoes propriedades;

	CanalWhatsApp(ObjectProvider<MensageiroWhatsApp> mensageiro, DisponibilidadeDoWhatsApp disponibilidade,
			PropriedadesDasNotificacoes propriedades) {
		this.mensageiro = mensageiro;
		this.disponibilidade = disponibilidade;
		this.propriedades = propriedades;
	}

	@Override
	public Canal canal() {
		return Canal.WHATSAPP;
	}

	@Override
	public boolean disponivel() {
		return disponibilidade.noCondominioAtual();
	}

	@Override
	public boolean entregar(ConteudoDaNotificacao conteudo, Destinatario destinatario) {
		MensageiroWhatsApp whatsapp = mensageiro.getIfAvailable();
		if (whatsapp == null || destinatario.telefone() == null || destinatario.telefone().isBlank()) {
			return false;
		}
		try {
			whatsapp.enviarAviso(destinatario.telefone(), conteudo.titulo(), conteudo.texto(),
					conteudo.link() == null ? propriedades.enderecoDoApp() : propriedades.enderecoDoApp() + conteudo.link());
			return true;
		}
		catch (IllegalStateException e) {
			throw new FalhaNaEntrega(e.getMessage(), e);
		}
	}

}
