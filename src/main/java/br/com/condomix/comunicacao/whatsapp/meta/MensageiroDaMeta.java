package br.com.condomix.comunicacao.whatsapp.meta;

import br.com.condomix.comunicacao.whatsapp.MensageiroWhatsApp;
import br.com.condomix.comunicacao.whatsapp.PropriedadesDoWhatsApp;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * WhatsApp pela API oficial da Meta (WhatsApp Cloud API). Os avisos usam o modelo aprovado pela Meta; as respostas do
 * atendimento são texto livre (a pessoa escreveu primeiro). O documento é enviado à Meta antes e depois mandado pelo id.
 */
@Component
@ConditionalOnProperty(name = "condomix.whatsapp.provedor", havingValue = "meta")
class MensageiroDaMeta implements MensageiroWhatsApp {

	/** Limites da Meta para as variáveis do modelo e o texto livre. */
	private static final int LIMITE_DA_VARIAVEL = 1000;

	private static final int LIMITE_DO_TEXTO = 4000;

	private final RestClient api;

	private final PropriedadesDoWhatsApp propriedades;

	@Autowired
	MensageiroDaMeta(PropriedadesDoWhatsApp propriedades) {
		this(RestClient.builder().requestFactory(fabrica(propriedades)), propriedades);
	}

	/** Para os testes, com um servidor de mentira ligado ao construtor. */
	MensageiroDaMeta(RestClient.Builder construtor, PropriedadesDoWhatsApp propriedades) {
		if (propriedades.numeroId() == null || propriedades.token() == null) {
			throw new IllegalStateException("WhatsApp da Meta sem o número (CONDOMIX_WHATSAPP_NUMERO_ID) ou o token (CONDOMIX_WHATSAPP_TOKEN)");
		}
		this.propriedades = propriedades;
		this.api = construtor.baseUrl(propriedades.url() + "/" + propriedades.numeroId())
				.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + propriedades.token())
				.build();
	}

	@Override
	public void enviarAviso(String telefone, String titulo, String texto, String link) {
		List<Map<String, String>> variaveis = List.of(titulo, texto, link).stream()
				.map(v -> Map.of("type", "text", "text", limitar(v, LIMITE_DA_VARIAVEL)))
				.toList();
		enviar(Map.of("messaging_product", "whatsapp", "to", telefone, "type", "template",
				"template", Map.of("name", propriedades.modeloDoAviso(),
						"language", Map.of("code", propriedades.idiomaDoModelo()),
						"components", List.of(Map.of("type", "body", "parameters", variaveis)))));
	}

	@Override
	public void enviarTexto(String telefone, String texto) {
		enviar(Map.of("messaging_product", "whatsapp", "to", telefone, "type", "text",
				"text", Map.of("body", limitar(texto, LIMITE_DO_TEXTO))));
	}

	@Override
	public void enviarDocumento(String telefone, String nomeDoArquivo, String tipo, byte[] conteudo, String legenda) {
		var partes = new LinkedMultiValueMap<String, Object>();
		partes.add("messaging_product", "whatsapp");
		partes.add("type", tipo);
		partes.add("file", new ByteArrayResource(conteudo) {
			@Override
			public String getFilename() {
				return nomeDoArquivo;
			}
		});
		MidiaEnviada midia = chamar(() -> api.post().uri("/media").contentType(MediaType.MULTIPART_FORM_DATA).body(partes)
				.retrieve().body(MidiaEnviada.class));
		if (midia == null || midia.id() == null) {
			throw new IllegalStateException("A Meta não devolveu o id do arquivo enviado");
		}
		enviar(Map.of("messaging_product", "whatsapp", "to", telefone, "type", "document",
				"document", Map.of("id", midia.id(), "filename", nomeDoArquivo, "caption", limitar(legenda, LIMITE_DA_VARIAVEL))));
	}

	private void enviar(Map<String, Object> mensagem) {
		chamar(() -> api.post().uri("/messages").contentType(MediaType.APPLICATION_JSON).body(mensagem)
				.retrieve().toBodilessEntity());
	}

	private static <T> T chamar(Supplier<T> chamada) {
		try {
			return chamada.get();
		}
		catch (RestClientException e) {
			throw new IllegalStateException("O WhatsApp (Meta) recusou ou não respondeu: " + e.getMessage(), e);
		}
	}

	private static String limitar(String texto, int tamanho) {
		String t = texto == null ? "" : texto;
		return t.length() <= tamanho ? t : t.substring(0, tamanho - 1) + "…";
	}

	private static JdkClientHttpRequestFactory fabrica(PropriedadesDoWhatsApp propriedades) {
		var fabrica = new JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(propriedades.tempoDeResposta()).build());
		fabrica.setReadTimeout(propriedades.tempoDeResposta());
		return fabrica;
	}

	record MidiaEnviada(String id) {
	}

}
