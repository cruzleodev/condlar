package br.com.condomix.comunicacao.atendimento;

import br.com.condomix.acesso.ContatosPorTelefone.Contato;
import br.com.condomix.comunicacao.whatsapp.MensageiroWhatsApp;
import br.com.condomix.compartilhado.TenantAtual;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

/**
 * Uma mensagem recebida pelo WhatsApp e quem a mandou: as pessoas com este celular, com acesso ao app, nos
 * condomínios que usam o WhatsApp. Ajuda a montar a resposta, condomínio por condomínio.
 */
public final class Conversa {

	private final String telefone;

	private final String mensagem;

	private final List<Contato> contatos;

	private final MensageiroWhatsApp whatsapp;

	Conversa(String telefone, String mensagem, List<Contato> contatos, MensageiroWhatsApp whatsapp) {
		this.telefone = telefone;
		this.mensagem = normalizar(mensagem);
		this.contatos = List.copyOf(contatos);
		this.whatsapp = whatsapp;
	}

	/** A mensagem em minúsculas, sem acentos e sem espaços sobrando (ex.: "2a via"). */
	public String mensagem() {
		return mensagem;
	}

	public String telefone() {
		return telefone;
	}

	public List<Contato> contatos() {
		return contatos;
	}

	/**
	 * Monta uma resposta com uma parte por condomínio, cada parte calculada dentro do condomínio. Com mais de um
	 * condomínio, cada parte vem com o nome dele em cima.
	 */
	public String porCondominio(Function<Contato, String> parte) {
		List<String> partes = new ArrayList<>();
		for (Contato contato : contatos) {
			String texto = TenantAtual.executarComo(contato.condominioId(), () -> parte.apply(contato));
			partes.add(contatos.size() > 1 ? "*" + contato.condominio() + "*\n" + texto : texto);
		}
		return String.join("\n\n", partes);
	}

	public void responder(String texto) {
		whatsapp.enviarTexto(telefone, texto);
	}

	public void enviarDocumento(String nome, String tipo, byte[] conteudo, String legenda) {
		whatsapp.enviarDocumento(telefone, nome, tipo, conteudo, legenda);
	}

	static String normalizar(String texto) {
		String semAcento = Normalizer.normalize(texto == null ? "" : texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		return semAcento.toLowerCase(Locale.ROOT).replaceAll("[ªº]", "a").replaceAll("\\s+", " ").strip();
	}

}
