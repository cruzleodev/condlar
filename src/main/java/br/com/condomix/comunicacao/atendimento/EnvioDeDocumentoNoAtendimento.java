package br.com.condomix.comunicacao.atendimento;

import br.com.condomix.compartilhado.TenantAtual;
import br.com.condomix.documentos.DocumentosParaAtendimento;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/** "D1", "d 2"...: manda o arquivo do documento com esse código na lista de documentos recentes. */
@Component
class EnvioDeDocumentoNoAtendimento implements AssuntoDoAtendimento {

	private static final Pattern CODIGO = Pattern.compile("^d ?(\\d{1,2})$");

	private final DocumentosDaConversa lista;

	private final DocumentosParaAtendimento documentos;

	EnvioDeDocumentoNoAtendimento(DocumentosDaConversa lista, DocumentosParaAtendimento documentos) {
		this.lista = lista;
		this.documentos = documentos;
	}

	@Override
	public boolean entende(String mensagem) {
		return CODIGO.matcher(mensagem).matches();
	}

	@Override
	public void atender(Conversa conversa) {
		var matcher = CODIGO.matcher(conversa.mensagem());
		matcher.matches();
		String codigo = "D" + Integer.parseInt(matcher.group(1));
		var item = lista.listar(conversa).stream().filter(i -> i.codigo().equals(codigo)).findFirst();
		if (item.isEmpty()) {
			conversa.responder("Não achei o documento " + codigo + ". Responda 4 para ver a lista.");
			return;
		}
		var arquivo = TenantAtual.executarComo(item.get().contato().condominioId(), () -> documentos.arquivo(item.get().documento().id()));
		if (arquivo.isEmpty()) {
			conversa.responder("O documento " + codigo + " não está mais disponível. Responda 4 para ver a lista.");
			return;
		}
		conversa.enviarDocumento(arquivo.get().nome(), arquivo.get().tipo(), arquivo.get().conteudo(), item.get().documento().titulo());
	}

	@Override
	public int ordem() {
		return 10;
	}

}
