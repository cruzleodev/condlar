package br.com.condomix.comunicacao.whatsapp.meta;

import br.com.condomix.comunicacao.whatsapp.MensageiroWhatsApp;
import br.com.condomix.comunicacao.whatsapp.MensageiroWhatsAppContrato;
import br.com.condomix.comunicacao.whatsapp.PropriedadesDoWhatsApp;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * A API da Meta (WhatsApp Cloud API) cumpre o contrato. A Meta é simulada, conferindo o que o Condomix envia: o token,
 * o modelo do aviso com as três variáveis, e o arquivo enviado antes do documento.
 */
class MensageiroDaMetaContratoTests extends MensageiroWhatsAppContrato {

	private static final String API = "https://graph.facebook.com/v21.0/123";

	private final RestClient.Builder construtor = RestClient.builder();

	private final MockRestServiceServer meta = MockRestServiceServer.bindTo(construtor).ignoreExpectOrder(true).build();

	private final List<String> corpos = new ArrayList<>();

	private final MensageiroDaMeta mensageiro;

	MensageiroDaMetaContratoTests() {
		meta.expect(ExpectedCount.manyTimes(), req -> assertThat(req.getURI().toString()).startsWith(API))
				.andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer token-da-meta"))
				.andExpect(req -> corpos.add(((MockClientHttpRequest) req).getBodyAsString()))
				.andRespond(req -> req.getURI().getPath().endsWith("/media")
						? withSuccess("{\"id\":\"midia-1\"}", MediaType.APPLICATION_JSON).createResponse(req)
						: withSuccess("{\"messages\":[{\"id\":\"wamid.1\"}]}", MediaType.APPLICATION_JSON).createResponse(req));
		mensageiro = new MensageiroDaMeta(construtor, new PropriedadesDoWhatsApp("meta", null, "123", "token-da-meta", null, null,
				"aviso_condomix", null, null));
	}

	@Override
	protected MensageiroWhatsApp mensageiro() {
		return mensageiro;
	}

	@Override
	protected String enviado() {
		return String.join("\n", corpos);
	}

	@Override
	protected void provedorForaDoAr() {
		meta.reset();
		meta.expect(ExpectedCount.manyTimes(), req -> { }).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE));
	}

	@Test
	void avisoUsaOModeloAprovadoEODocumentoVaiPeloIdDoArquivo() {
		mensageiro.enviarAviso(TELEFONE, "Reserva confirmada", "Salão, sábado", "https://app/reservas");
		assertThat(corpos.getFirst()).contains("\"type\":\"template\"", "\"name\":\"aviso_condomix\"", "\"code\":\"pt_BR\"",
				"\"to\":\"5591999998888\"");
		mensageiro.enviarDocumento(TELEFONE, "ata.pdf", "application/pdf", new byte[] { 1, 2, 3 }, "Ata");
		assertThat(corpos.getLast()).contains("\"type\":\"document\"", "\"id\":\"midia-1\"", "\"filename\":\"ata.pdf\"");
	}

}
