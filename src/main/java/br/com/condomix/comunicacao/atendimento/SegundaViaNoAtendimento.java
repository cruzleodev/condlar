package br.com.condomix.comunicacao.atendimento;

import br.com.condomix.acesso.ContatosPorTelefone.Contato;
import br.com.condomix.compartilhado.FormatoBrasileiro;
import br.com.condomix.compartilhado.TenantAtual;
import br.com.condomix.financeiro.DebitosParaAtendimento;
import br.com.condomix.financeiro.DebitosParaAtendimento.DebitoEmAberto;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * "2", "2ª via", "boleto" ou "pix": para cada cobrança em aberto (as mais antigas primeiro), uma mensagem com o boleto
 * e outra só com o Pix copia e cola, para a pessoa copiar a mensagem inteira com um toque.
 */
@Component
class SegundaViaNoAtendimento implements AssuntoDoAtendimento {

	/** Mais que isso fica cansativo no WhatsApp: o resto, no app. */
	private static final int NO_MAXIMO = 3;

	private final DebitosParaAtendimento debitos;

	SegundaViaNoAtendimento(DebitosParaAtendimento debitos) {
		this.debitos = debitos;
	}

	@Override
	public boolean entende(String mensagem) {
		return mensagem.equals("2") || mensagem.contains("2a via") || mensagem.contains("segunda via")
				|| mensagem.contains("boleto") || mensagem.equals("pix") || mensagem.contains(" pix") || mensagem.startsWith("pix ");
	}

	@Override
	public void atender(Conversa conversa) {
		int enviadas = 0;
		int total = 0;
		for (Contato contato : conversa.contatos()) {
			List<DebitoEmAberto> abertos = TenantAtual.executarComo(contato.condominioId(), () -> debitos.emAberto(contato.usuarioId()));
			total += abertos.size();
			for (DebitoEmAberto d : abertos) {
				if (enviadas == NO_MAXIMO) {
					break;
				}
				enviar(conversa, contato, d);
				enviadas++;
			}
		}
		if (total == 0) {
			conversa.responder("Nada em aberto. 👍");
		}
		else if (total > enviadas) {
			conversa.responder("Mandei as " + enviadas + " cobranças mais antigas. As outras estão no app, em Débitos.");
		}
	}

	private static void enviar(Conversa conversa, Contato contato, DebitoEmAberto d) {
		String titulo = (conversa.contatos().size() > 1 ? "*" + contato.condominio() + "*\n" : "")
				+ d.descricao() + " (" + d.unidade() + ")\n" + FormatoBrasileiro.moeda(d.valor())
				+ (d.vencida() ? ", venceu em " : ", vence em ") + FormatoBrasileiro.data(d.vencimento());
		if (d.pixCopiaECola() == null && d.linhaDigitavel() == null) {
			conversa.responder(titulo + "\n\nO boleto desta cobrança ainda não está disponível. Fale com o síndico.");
			return;
		}
		StringBuilder boleto = new StringBuilder(titulo);
		if (d.linhaDigitavel() != null) {
			boleto.append("\n\nLinha digitável do boleto:\n").append(d.linhaDigitavel());
		}
		if (d.urlDoBoleto() != null) {
			boleto.append("\n\nBoleto em PDF: ").append(d.urlDoBoleto());
		}
		if (d.pixCopiaECola() != null) {
			boleto.append("\n\nO Pix copia e cola vem na próxima mensagem.");
		}
		conversa.responder(boleto.toString());
		if (d.pixCopiaECola() != null) {
			conversa.responder(d.pixCopiaECola());
		}
	}

}
