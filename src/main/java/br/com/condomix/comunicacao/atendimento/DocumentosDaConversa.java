package br.com.condomix.comunicacao.atendimento;

import br.com.condomix.acesso.ContatosPorTelefone.Contato;
import br.com.condomix.compartilhado.TenantAtual;
import br.com.condomix.documentos.DocumentosParaAtendimento;
import br.com.condomix.documentos.DocumentosParaAtendimento.DocumentoResumido;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * A lista numerada (D1, D2...) dos documentos recentes dos condomínios da pessoa. A mesma ordem serve para mostrar a
 * lista e para achar o documento quando a pessoa responde com o código: o atendimento não guarda conversa.
 */
@Component
class DocumentosDaConversa {

	static final int POR_CONDOMINIO = 5;

	private final DocumentosParaAtendimento documentos;

	DocumentosDaConversa(DocumentosParaAtendimento documentos) {
		this.documentos = documentos;
	}

	record Item(String codigo, Contato contato, DocumentoResumido documento) {
	}

	List<Item> listar(Conversa conversa) {
		List<Item> itens = new ArrayList<>();
		for (Contato contato : conversa.contatos()) {
			List<DocumentoResumido> recentes = TenantAtual.executarComo(contato.condominioId(), () -> documentos.recentes(POR_CONDOMINIO));
			for (DocumentoResumido documento : recentes) {
				itens.add(new Item("D" + (itens.size() + 1), contato, documento));
			}
		}
		return itens;
	}

}
