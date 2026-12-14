package br.com.condomix.comunicacao.atendimento;

import br.com.condomix.compartilhado.FormatoBrasileiro;
import br.com.condomix.financeiro.DebitosParaAtendimento;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/** "1" ou "débitos": o que está em aberto, com o valor atualizado e o vencimento. */
@Component
class DebitosNoAtendimento implements AssuntoDoAtendimento {

	private final DebitosParaAtendimento debitos;

	DebitosNoAtendimento(DebitosParaAtendimento debitos) {
		this.debitos = debitos;
	}

	@Override
	public boolean entende(String mensagem) {
		return mensagem.equals("1") || mensagem.contains("debito") || mensagem.contains("divida") || mensagem.contains("devendo");
	}

	@Override
	public void atender(Conversa conversa) {
		conversa.responder(conversa.porCondominio(contato -> {
			var abertos = debitos.emAberto(contato.usuarioId());
			if (abertos.isEmpty()) {
				return "Nada em aberto. 👍";
			}
			return abertos.stream()
					.map(d -> "• " + d.descricao() + " (" + d.unidade() + "): " + FormatoBrasileiro.moeda(d.valor())
							+ (d.vencida() ? ", venceu em " : ", vence em ") + FormatoBrasileiro.data(d.vencimento()))
					.collect(Collectors.joining("\n"));
		}) + "\n\nPara a 2ª via e o Pix, responda 2.");
	}

}
