package br.com.condomix.comunicacao.atendimento;

import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/** "4" ou "documentos": os documentos mais recentes, cada um com um código para pedir o arquivo (ex.: D1). */
@Component
class DocumentosNoAtendimento implements AssuntoDoAtendimento {

	private final DocumentosDaConversa lista;

	DocumentosNoAtendimento(DocumentosDaConversa lista) {
		this.lista = lista;
	}

	@Override
	public boolean entende(String mensagem) {
		return mensagem.equals("4") || mensagem.contains("documento") || mensagem.contains("convencao") || mensagem.contains("regimento")
				|| mensagem.matches(".*\\batas?\\b.*");
	}

	@Override
	public void atender(Conversa conversa) {
		var itens = lista.listar(conversa);
		if (itens.isEmpty()) {
			conversa.responder("Ainda não há documentos publicados.");
			return;
		}
		boolean variosCondominios = conversa.contatos().size() > 1;
		conversa.responder("Documentos recentes:\n" + itens.stream()
				.map(i -> i.codigo() + " – " + i.documento().titulo() + " (" + i.documento().categoria()
						+ (variosCondominios ? ", " + i.contato().condominio() : "") + ")")
				.collect(Collectors.joining("\n"))
				+ "\n\nPara receber o arquivo, responda com o código, por exemplo: " + itens.getFirst().codigo() + ".");
	}

	/** Depois do envio do arquivo ("d1"), que é mais específico. */
	@Override
	public int ordem() {
		return 200;
	}

}
