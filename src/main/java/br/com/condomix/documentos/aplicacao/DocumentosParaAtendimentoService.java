package br.com.condomix.documentos.aplicacao;

import br.com.condomix.documentos.DocumentosParaAtendimento;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
class DocumentosParaAtendimentoService implements DocumentosParaAtendimento {

	private final ConsultaDeDocumentos consulta;

	DocumentosParaAtendimentoService(ConsultaDeDocumentos consulta) {
		this.consulta = consulta;
	}

	@Override
	public List<DocumentoResumido> recentes(int quantos) {
		return consulta.listar(null, null, 0, quantos).stream()
				.map(d -> new DocumentoResumido(d.getId(), d.getTitulo(), d.getCategoria().rotulo()))
				.toList();
	}

	@Override
	public Optional<ArquivoParaEnviar> arquivo(UUID documentoId) {
		try {
			var aberto = consulta.abrirArquivo(documentoId);
			try (InputStream conteudo = aberto.conteudo()) {
				return Optional.of(new ArquivoParaEnviar(aberto.arquivo().nome(), aberto.arquivo().tipoConteudo(),
						conteudo.readAllBytes()));
			}
		}
		catch (DocumentoNaoEncontradoException e) {
			return Optional.empty();
		}
		catch (IOException e) {
			throw new UncheckedIOException("Não foi possível ler o arquivo do documento", e);
		}
	}

}
