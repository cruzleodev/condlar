package br.com.condomix.comunicacao.whatsapp.simulado;

import br.com.condomix.comunicacao.whatsapp.MensageiroWhatsApp;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;

/**
 * WhatsApp de mentira, para testar sem conta na Meta: nada sai do servidor. Guarda as últimas mensagens (enviadas e
 * recebidas) na memória, para a tela de testes da plataforma mostrar a conversa. Some quando o servidor reinicia.
 */
@Component
@ConditionalOnProperty(name = "condomix.whatsapp.provedor", havingValue = "simulado")
public class MensageiroSimulado implements MensageiroWhatsApp {

	private static final int GUARDADAS = 500;

	/** @param doCondomix verdadeiro: o Condomix mandou; falso: a pessoa escreveu */
	public record MensagemSimulada(String telefone, boolean doCondomix, String tipo, String texto, Instant momento) {
	}

	private final Deque<MensagemSimulada> mensagens = new ConcurrentLinkedDeque<>();

	private final Clock relogio;

	private volatile boolean foraDoAr;

	public MensageiroSimulado(Clock relogio) {
		this.relogio = relogio;
	}

	@Override
	public void enviarAviso(String telefone, String titulo, String texto, String link) {
		guardar(telefone, true, "AVISO", "*" + titulo + "*\n" + texto + "\n\nAbra no Condomix: " + link
				+ "\nPara não receber mais avisos por aqui, responda SAIR.");
	}

	@Override
	public void enviarTexto(String telefone, String texto) {
		guardar(telefone, true, "TEXTO", texto);
	}

	@Override
	public void enviarDocumento(String telefone, String nomeDoArquivo, String tipo, byte[] conteudo, String legenda) {
		guardar(telefone, true, "DOCUMENTO", "📄 " + nomeDoArquivo + " (" + Math.max(1, conteudo.length / 1024) + " KB)"
				+ (legenda == null || legenda.isBlank() ? "" : "\n" + legenda));
	}

	/** O que a pessoa escreveu (a tela de testes faz o papel do celular). */
	public void recebida(String telefone, String texto) {
		mensagens.addLast(new MensagemSimulada(telefone, false, "TEXTO", texto, Instant.now(relogio)));
		limitar();
	}

	/** A conversa com um número, da mais antiga para a mais nova. */
	public List<MensagemSimulada> conversa(String telefone) {
		return mensagens.stream().filter(m -> m.telefone().equals(telefone)).toList();
	}

	/** Os números com mensagens, do mais recente para o mais antigo. */
	public List<String> telefones() {
		var ordem = new ArrayList<>(mensagens);
		java.util.Collections.reverse(ordem);
		return List.copyOf(ordem.stream().map(MensagemSimulada::telefone).collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new)));
	}

	/** Para os testes: daqui em diante, o envio falha como se a Meta estivesse fora do ar. */
	public void simularForaDoAr(boolean foraDoAr) {
		this.foraDoAr = foraDoAr;
	}

	private void guardar(String telefone, boolean doCondomix, String tipo, String texto) {
		if (foraDoAr) {
			throw new IllegalStateException("WhatsApp simulado fora do ar");
		}
		mensagens.addLast(new MensagemSimulada(telefone, doCondomix, tipo, texto, Instant.now(relogio)));
		limitar();
	}

	private void limitar() {
		while (mensagens.size() > GUARDADAS) {
			mensagens.pollFirst();
		}
	}

}
