package br.com.condomix.comunicacao.whatsapp;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Configuração do WhatsApp. {@code provedor}: {@code desligado} (padrão), {@code simulado} (testes, sem a Meta) ou
 * {@code meta} (a API oficial, WhatsApp Cloud API). Os segredos vêm só de variáveis de ambiente.
 *
 * @param numeroId          o id do número do Condomix na Meta (Phone number ID)
 * @param token             o token de acesso permanente da Meta
 * @param segredoDoApp      o segredo do app na Meta: confere a assinatura dos avisos (webhook) que chegam
 * @param tokenDeVerificacao o texto combinado com a Meta para ligar o webhook
 * @param modeloDoAviso     o nome do modelo de mensagem aprovado pela Meta para os avisos (com título, texto e link)
 */
@ConfigurationProperties("condomix.whatsapp")
public record PropriedadesDoWhatsApp(String provedor, String url, String numeroId, String token, String segredoDoApp,
		String tokenDeVerificacao, String modeloDoAviso, String idiomaDoModelo, Duration tempoDeResposta) {

	public PropriedadesDoWhatsApp {
		provedor = provedor == null || provedor.isBlank() ? "desligado" : provedor;
		url = url == null || url.isBlank() ? "https://graph.facebook.com/v21.0" : url;
		modeloDoAviso = modeloDoAviso == null || modeloDoAviso.isBlank() ? "aviso_condomix" : modeloDoAviso;
		idiomaDoModelo = idiomaDoModelo == null || idiomaDoModelo.isBlank() ? "pt_BR" : idiomaDoModelo;
		tempoDeResposta = tempoDeResposta == null ? Duration.ofSeconds(20) : tempoDeResposta;
	}

}
