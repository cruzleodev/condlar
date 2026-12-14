package br.com.condomix.comunicacao.atendimento;

/**
 * Um assunto que o atendimento pelo WhatsApp sabe responder (SOLID: O). Um assunto novo é uma classe nova; o
 * atendimento pergunta a cada um se entende a mensagem, na ordem de {@link #ordem()}.
 */
interface AssuntoDoAtendimento {

	/** @param mensagem já normalizada (minúsculas, sem acentos), ex.: "1", "debitos", "2a via" */
	boolean entende(String mensagem);

	void atender(Conversa conversa);

	/** Menor primeiro: quando dois entendem a mesma mensagem, vale o de menor ordem. */
	default int ordem() {
		return 100;
	}

}
