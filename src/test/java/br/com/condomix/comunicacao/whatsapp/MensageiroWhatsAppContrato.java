package br.com.condomix.comunicacao.whatsapp;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * O que todo {@link MensageiroWhatsApp} cumpre (SOLID: L): a API da Meta e o simulado. Quem chama não percebe a
 * diferença: o aviso leva título, texto e link; texto e documento chegam; provedor fora do ar vira
 * {@link IllegalStateException}, que a entrega trata como "tentar de novo".
 */
public abstract class MensageiroWhatsAppContrato {

	protected static final String TELEFONE = "5591999998888";

	protected abstract MensageiroWhatsApp mensageiro();

	/** Tudo o que chegou ao provedor até agora, em texto, para conferir o conteúdo. */
	protected abstract String enviado();

	/** Daqui em diante, o provedor recusa. */
	protected abstract void provedorForaDoAr();

	@Test
	void avisoLevaTituloTextoELink() {
		mensageiro().enviarAviso(TELEFONE, "Nova cobrança", "Taxa de dezembro: R$ 500,00", "https://app.condomix.com.br/debitos");
		assertThat(enviado()).contains("Nova cobrança", "Taxa de dezembro: R$ 500,00", "https://app.condomix.com.br/debitos");
	}

	@Test
	void textoEDocumentoChegam() {
		mensageiro().enviarTexto(TELEFONE, "1 – Meus débitos");
		mensageiro().enviarDocumento(TELEFONE, "convencao.pdf", "application/pdf", "%PDF-1.7".getBytes(StandardCharsets.UTF_8),
				"Convenção do condomínio");
		assertThat(enviado()).contains("1 – Meus débitos", "convencao.pdf", "Convenção do condomínio");
	}

	@Test
	void provedorForaDoArViraIllegalState() {
		provedorForaDoAr();
		assertThatThrownBy(() -> mensageiro().enviarTexto(TELEFONE, "oi")).isInstanceOf(IllegalStateException.class);
	}

}
