package br.com.condomix.documentos;

import java.util.List;
import java.util.UUID;

/** Os documentos do condomínio atual para o atendimento pelo WhatsApp (SOLID: I): a lista e o arquivo. */
public interface DocumentosParaAtendimento {

	/** Os mais recentes, publicados primeiro. */
	List<DocumentoResumido> recentes(int quantos);

	/** O arquivo para enviar; vazio se o documento não existe mais neste condomínio. */
	java.util.Optional<ArquivoParaEnviar> arquivo(UUID documentoId);

	record DocumentoResumido(UUID id, String titulo, String categoria) {
	}

	record ArquivoParaEnviar(String nome, String tipo, byte[] conteudo) {
	}

}
