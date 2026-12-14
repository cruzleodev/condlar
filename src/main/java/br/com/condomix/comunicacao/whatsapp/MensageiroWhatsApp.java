package br.com.condomix.comunicacao.whatsapp;

/**
 * Envia mensagens pelo WhatsApp (SOLID: D). Implementações: a API oficial da Meta e a simulada, para testar sem conta
 * na Meta. Só existe um bean quando o WhatsApp está ligado ({@code condomix.whatsapp.provedor}). Falhas do provedor
 * viram {@link IllegalStateException}, com uma mensagem em português.
 */
public interface MensageiroWhatsApp {

	/**
	 * Aviso que o Condomix começa (fora da conversa): usa o modelo aprovado pela Meta, com o título, o texto e o link.
	 *
	 * @param telefone no formato do WhatsApp, ex.: 5591999998888
	 */
	void enviarAviso(String telefone, String titulo, String texto, String link);

	/** Resposta numa conversa que a pessoa começou (até 24 horas depois da última mensagem dela). */
	void enviarTexto(String telefone, String texto);

	/** Um arquivo (ex.: a convenção em PDF), como resposta numa conversa. */
	void enviarDocumento(String telefone, String nomeDoArquivo, String tipo, byte[] conteudo, String legenda);

}
