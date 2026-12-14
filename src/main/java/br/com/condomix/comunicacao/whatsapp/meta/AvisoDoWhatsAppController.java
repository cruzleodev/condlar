package br.com.condomix.comunicacao.whatsapp.meta;

import br.com.condomix.comunicacao.atendimento.AtendimentoPorWhatsApp;
import br.com.condomix.comunicacao.whatsapp.MensageiroWhatsApp;
import br.com.condomix.comunicacao.whatsapp.MensagensJaRecebidas;
import br.com.condomix.comunicacao.whatsapp.PropriedadesDoWhatsApp;
import io.swagger.v3.oas.annotations.Hidden;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * Os avisos (webhook) que a Meta manda quando alguém escreve para o Condomix no WhatsApp. Aberto (sem login), por isso
 * confere a assinatura de cada aviso com o segredo do app. Responde 200 sempre que o aviso é legítimo, mesmo se o
 * atendimento falhar, para a Meta não reenviar sem parar.
 */
@Hidden
@RestController
@RequestMapping("/api/avisos/whatsapp")
@ConditionalOnProperty(name = "condomix.whatsapp.provedor", havingValue = "meta")
class AvisoDoWhatsAppController {

	private static final Logger log = LoggerFactory.getLogger(AvisoDoWhatsAppController.class);

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private final PropriedadesDoWhatsApp propriedades;

	private final AtendimentoPorWhatsApp atendimento;

	private final MensagensJaRecebidas recebidas;

	private final MensageiroWhatsApp whatsapp;

	AvisoDoWhatsAppController(PropriedadesDoWhatsApp propriedades, AtendimentoPorWhatsApp atendimento,
			MensagensJaRecebidas recebidas, MensageiroWhatsApp whatsapp) {
		this.propriedades = propriedades;
		this.atendimento = atendimento;
		this.recebidas = recebidas;
		this.whatsapp = whatsapp;
	}

	/** A Meta confere o endereço ao ligar o webhook: devolve o desafio se o token combinado bater. */
	@GetMapping
	ResponseEntity<String> verificar(@RequestParam(name = "hub.mode", required = false) String modo,
			@RequestParam(name = "hub.verify_token", required = false) String token,
			@RequestParam(name = "hub.challenge", required = false) String desafio) {
		String esperado = propriedades.tokenDeVerificacao();
		if ("subscribe".equals(modo) && esperado != null && !esperado.isBlank() && iguais(esperado, token)) {
			return ResponseEntity.ok(desafio);
		}
		return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
	}

	@PostMapping
	ResponseEntity<Void> receber(@RequestBody String corpo,
			@RequestHeader(name = "X-Hub-Signature-256", required = false) String assinatura) {
		if (!assinaturaValida(corpo, assinatura)) {
			return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
		}
		try {
			for (JsonNode entrada : JSON.readTree(corpo).path("entry")) {
				for (JsonNode mudanca : entrada.path("changes")) {
					for (JsonNode mensagem : mudanca.path("value").path("messages")) {
						atender(mensagem);
					}
				}
			}
		}
		catch (RuntimeException e) {
			log.warn("Falha ao tratar um aviso do WhatsApp", e);
		}
		return ResponseEntity.ok().build();
	}

	private void atender(JsonNode mensagem) {
		String id = mensagem.path("id").asString("");
		String de = mensagem.path("from").asString("");
		if (id.isBlank() || de.isBlank() || !recebidas.primeiraVez(id)) {
			return;
		}
		if ("text".equals(mensagem.path("type").asString(""))) {
			atendimento.receber(de, mensagem.path("text").path("body").asString(""));
		}
		else {
			whatsapp.enviarTexto(de, "Por enquanto, só entendo mensagens de texto. Responda MENU para ver as opções.");
		}
	}

	/** "sha256=" + HMAC-SHA256 do corpo, com o segredo do app. Sem segredo configurado, nada passa. */
	private boolean assinaturaValida(String corpo, String assinatura) {
		String segredo = propriedades.segredoDoApp();
		if (segredo == null || segredo.isBlank() || assinatura == null || !assinatura.startsWith("sha256=")) {
			return false;
		}
		try {
			Mac hmac = Mac.getInstance("HmacSHA256");
			hmac.init(new SecretKeySpec(segredo.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			String esperada = HexFormat.of().formatHex(hmac.doFinal(corpo.getBytes(StandardCharsets.UTF_8)));
			return iguais(esperada, assinatura.substring("sha256=".length()));
		}
		catch (GeneralSecurityException e) {
			throw new IllegalStateException(e);
		}
	}

	private static boolean iguais(String a, String b) {
		return b != null && MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
	}

}
