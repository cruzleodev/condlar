package br.com.condomix.comunicacao.atendimento;

import br.com.condomix.comunicacao.aplicacao.PreferenciasDeNotificacoes;
import br.com.condomix.comunicacao.aplicacao.PreferenciasDeNotificacoes.Escolha;
import br.com.condomix.comunicacao.dominio.Canal;
import br.com.condomix.comunicacao.dominio.GrupoDeNotificacao;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.Objects;
import java.util.Set;

/**
 * "SAIR" para de mandar avisos pelo WhatsApp (todos os assuntos, em todos os logins com este celular); "VOLTAR"
 * liga de novo. Exigência da Meta e da LGPD: parar tem que ser fácil. O atendimento continua respondendo.
 */
@Component
class AvisosNoAtendimento implements AssuntoDoAtendimento {

	private static final Set<String> PARAR = Set.of("sair", "parar", "pare", "stop", "cancelar avisos", "nao quero mais");

	private final PreferenciasDeNotificacoes preferencias;

	AvisosNoAtendimento(PreferenciasDeNotificacoes preferencias) {
		this.preferencias = preferencias;
	}

	@Override
	public boolean entende(String mensagem) {
		return PARAR.contains(mensagem) || mensagem.equals("voltar");
	}

	@Override
	public void atender(Conversa conversa) {
		boolean ligar = conversa.mensagem().equals("voltar");
		var escolhas = Arrays.stream(GrupoDeNotificacao.values()).map(g -> new Escolha(g, Canal.WHATSAPP, ligar)).toList();
		conversa.contatos().stream().map(c -> c.usuarioId()).filter(Objects::nonNull).distinct()
				.forEach(usuario -> preferencias.alterar(usuario, escolhas));
		conversa.responder(ligar
				? "Pronto: você volta a receber os avisos do Condomix por aqui. Para parar, responda SAIR."
				: "Pronto: você não vai mais receber avisos do Condomix por aqui. Para voltar, responda VOLTAR.\n\n"
						+ "O atendimento continua: responda MENU quando precisar.");
	}

	@Override
	public int ordem() {
		return 1;
	}

}
