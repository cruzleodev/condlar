package br.com.condomix.comunicacao.whatsapp.meta;

import br.com.condomix.comunicacao.atendimento.AtendimentoPorWhatsApp;
import br.com.condomix.comunicacao.whatsapp.MensageiroWhatsApp;
import br.com.condomix.comunicacao.whatsapp.MensagensJaRecebidas;
import br.com.condomix.comunicacao.whatsapp.PropriedadesDoWhatsApp;
import org.junit.jupiter.api.Test;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** O webhook da Meta: liga com o token combinado, só aceita avisos assinados e não responde duas vezes. */
class AvisoDoWhatsAppControllerTests {

	private final AtendimentoPorWhatsApp atendimento = mock(AtendimentoPorWhatsApp.class);

	private final MensagensJaRecebidas recebidas = mock(MensagensJaRecebidas.class);

	private final MensageiroWhatsApp whatsapp = mock(MensageiroWhatsApp.class);

	private final AvisoDoWhatsAppController webhook = new AvisoDoWhatsAppController(new PropriedadesDoWhatsApp("meta", null, "123",
			"token", "segredo-do-app", "combinado", null, null, null), atendimento, recebidas, whatsapp);

	@Test
	void ligaSoComOTokenCombinado() {
		assertThat(webhook.verificar("subscribe", "combinado", "desafio-123").getBody()).isEqualTo("desafio-123");
		assertThat(webhook.verificar("subscribe", "outro", "desafio-123").getStatusCode().value()).isEqualTo(403);
	}

	@Test
	void mensagemDeTextoAssinadaVaiParaOAtendimentoUmaVezSo() throws Exception {
		String corpo = aviso("wamid.1", "text", "\"text\":{\"body\":\"2a via\"}");
		when(recebidas.primeiraVez("wamid.1")).thenReturn(true, false);

		assertThat(webhook.receber(corpo, "sha256=00").getStatusCode().value()).as("assinatura errada").isEqualTo(403);
		assertThat(webhook.receber(corpo, null).getStatusCode().value()).as("sem assinatura").isEqualTo(403);
		verify(atendimento, never()).receber(anyString(), anyString());

		assertThat(webhook.receber(corpo, assinar(corpo)).getStatusCode().value()).isEqualTo(200);
		assertThat(webhook.receber(corpo, assinar(corpo)).getStatusCode().value()).as("a Meta reenviou").isEqualTo(200);
		verify(atendimento).receber("5591999998888", "2a via");
	}

	@Test
	void audioRecebeExplicacao() throws Exception {
		String corpo = aviso("wamid.2", "audio", "\"audio\":{\"id\":\"a1\"}");
		when(recebidas.primeiraVez("wamid.2")).thenReturn(true);
		webhook.receber(corpo, assinar(corpo));
		verify(whatsapp).enviarTexto("5591999998888", "Por enquanto, só entendo mensagens de texto. Responda MENU para ver as opções.");
		verify(atendimento, never()).receber(anyString(), anyString());
	}

	private static String aviso(String id, String tipo, String conteudo) {
		return """
				{"object":"whatsapp_business_account","entry":[{"id":"1","changes":[{"field":"messages","value":{
				"messaging_product":"whatsapp","messages":[{"from":"5591999998888","id":"%s","timestamp":"1","type":"%s",%s}]}}]}]}"""
				.formatted(id, tipo, conteudo);
	}

	private static String assinar(String corpo) throws Exception {
		Mac hmac = Mac.getInstance("HmacSHA256");
		hmac.init(new SecretKeySpec("segredo-do-app".getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
		return "sha256=" + HexFormat.of().formatHex(hmac.doFinal(corpo.getBytes(StandardCharsets.UTF_8)));
	}

}
