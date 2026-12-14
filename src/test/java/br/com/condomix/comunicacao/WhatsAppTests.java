package br.com.condomix.comunicacao;

import br.com.condomix.CenarioDeTeste;
import br.com.condomix.TestcontainersConfiguration;
import br.com.condomix.acesso.Perfil;
import br.com.condomix.acesso.Usuario;
import br.com.condomix.comunicacao.aplicacao.EntregaDeNotificacoes;
import br.com.condomix.comunicacao.atendimento.AtendimentoPorWhatsApp;
import br.com.condomix.comunicacao.whatsapp.simulado.MensageiroSimulado;
import br.com.condomix.comunicacao.whatsapp.simulado.MensageiroSimulado.MensagemSimulada;
import br.com.condomix.financeiro.aplicacao.ProcessadorDeBoletos;
import br.com.condomix.plataforma.AssinaturasParaFaturamento;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * O WhatsApp (etapa 20), com o WhatsApp simulado: o adicional contratado pelo administrador (e o preço na fatura), os
 * avisos pelo WhatsApp e o atendimento (débitos, 2ª via, reservas, documentos, SAIR), e quem não pode ser atendido.
 */
@Import({ TestcontainersConfiguration.class, CenarioDeTeste.class })
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WhatsAppTests {

	@Autowired MockMvc mvc;
	@Autowired CenarioDeTeste cenario;
	@Autowired MensageiroSimulado whatsapp;
	@Autowired AtendimentoPorWhatsApp atendimento;
	@Autowired EntregaDeNotificacoes entrega;
	@Autowired ProcessadorDeBoletos processador;
	@Autowired AssinaturasParaFaturamento assinaturas;

	UUID condominio;
	String sindico;
	String admin;
	String unidade;
	String tokenAna;
	String celularAna;
	String pessoaAna;

	@BeforeEach
	void prepararCondominioComUmaProprietariaComCelular() throws Exception {
		condominio = cenario.condominio("Residencial do WhatsApp " + UUID.randomUUID());
		sindico = cenario.token(cenario.comPapel(condominio, Perfil.SINDICO));
		admin = cenario.token(cenario.administrador());
		enviar(put("/api/financeiro/configuracao"), sindico, """
				{"tipoRateio": "IGUALITARIO", "diaVencimento": 10, "multaPercentual": 2, "jurosMensalPercentual": 1,
				 "fundoReservaPercentual": 0}""").andExpect(status().isOk());
		unidade = JsonPath.read(enviar(post("/api/unidades"), sindico, """
				{"identificacao": "101", "tipo": "APARTAMENTO"}""").andReturn().getResponse().getContentAsString(), "$.id");
		celularAna = celularNovo();
		Usuario ana = cenario.usuario("ana");
		cenario.perfil(condominio, ana, Perfil.MORADOR);
		pessoaAna = cadastrar(condominio, sindico, "Ana Proprietária", ana, celularAna, unidade);
		tokenAna = cenario.token(ana);
	}

	@Test
	void adicionalContratadoEntraNaFaturaENoHistorico() throws Exception {
		enviar(put("/api/plataforma/planos/{codigo}/precos", "COMPLETO"), admin, """
				{"mensal": 199.90, "semestral": 1100, "anual": 2000}""").andExpect(status().isOk());
		enviar(put("/api/plataforma/planos/{codigo}/precos", "WHATSAPP"), admin, """
				{"mensal": 49.90, "semestral": 270, "anual": 500}""").andExpect(status().isOk());
		mvc.perform(get("/api/plataforma/condominios/{id}/adicionais", condominio).header("Authorization", admin))
				.andExpect(jsonPath("$[?(@.codigo == 'WHATSAPP')].contratado").value(hasItem(false)));
		enviar(put("/api/plataforma/condominios/{id}/adicionais/{codigo}", condominio, "WHATSAPP"), sindico, """
				{"contratado": true}""").andExpect(status().isForbidden());

		contratar(condominio);
		mvc.perform(get("/api/plataforma/condominios/{id}/adicionais", condominio).header("Authorization", admin))
				.andExpect(jsonPath("$[?(@.codigo == 'WHATSAPP')].contratado").value(hasItem(true)))
				.andExpect(jsonPath("$[?(@.codigo == 'WHATSAPP')].preco").value(hasItem(49.90)));
		mvc.perform(get("/api/plataforma/condominios/{id}/historico", condominio).header("Authorization", admin))
				.andExpect(jsonPath("$[0].tipo").value("ADICIONAL_CONTRATADO"));
		var naTela = assinaturas.doCondominio(condominio).orElseThrow();
		assertThat(naTela.nomeDoPlano()).isEqualTo("Completo + WhatsApp");
		assertThat(naTela.preco()).isEqualByComparingTo("249.80");

		enviar(put("/api/plataforma/condominios/{id}/assinatura", condominio), admin, """
				{"plano": "COMPLETO", "periodicidade": "MENSAL", "status": "ATIVA"}""").andExpect(status().isOk());
		var naFatura = assinaturas.cobraveis().stream().filter(a -> a.condominioId().equals(condominio)).findFirst().orElseThrow();
		assertThat(naFatura.nomeDoPlano()).isEqualTo("Completo + WhatsApp");
		assertThat(naFatura.preco()).isEqualByComparingTo(new BigDecimal("249.80"));

		enviar(put("/api/plataforma/condominios/{id}/adicionais/{codigo}", condominio, "WHATSAPP"), admin, """
				{"contratado": false}""").andExpect(status().isOk());
		mvc.perform(get("/api/plataforma/condominios/{id}/historico", condominio).header("Authorization", admin))
				.andExpect(jsonPath("$[0].tipo").value("ADICIONAL_CANCELADO"));
		assertThat(assinaturas.doCondominio(condominio).orElseThrow().nomeDoPlano()).isEqualTo("Completo");
	}

	@Test
	void avisoDeCobrancaChegaPeloWhatsAppSoComOAdicional() throws Exception {
		mvc.perform(get("/api/notificacoes/preferencias").header("Authorization", tokenAna))
				.andExpect(jsonPath("$.whatsappLigado").value(false))
				.andExpect(jsonPath("$.celularCadastrado").value(true));
		avulsa("Multa por barulho");
		notificacoes(tokenAna, 1);
		entrega.entregarPendentes();
		assertThat(whatsapp.conversa(celularAna)).as("sem o adicional, nada pelo WhatsApp").isEmpty();

		contratar(condominio);
		mvc.perform(get("/api/notificacoes/preferencias").header("Authorization", tokenAna))
				.andExpect(jsonPath("$.whatsappLigado").value(true))
				.andExpect(jsonPath("$.grupos[0].whatsapp").value(true));
		avulsa("Taxa extra da obra");
		notificacoes(tokenAna, 2);
		entrega.entregarPendentes();
		assertThat(whatsapp.conversa(celularAna)).singleElement().satisfies(m -> {
			assertThat(m.tipo()).isEqualTo("AVISO");
			assertThat(m.texto()).contains("Nova cobrança", "Taxa extra da obra", "/debitos", "responda SAIR");
		});
	}

	@Test
	void atendimentoRespondeDebitosSegundaViaReservasEDocumentos() throws Exception {
		contratar(condominio);
		// O banco exige o CPF de quem responde pela cobrança para emitir o boleto.
		enviar(put("/api/pessoas/{id}", pessoaAna), sindico, """
				{"nome": "Ana Proprietária", "documento": "52998224725", "telefone": "+%s"}""".formatted(celularAna))
				.andExpect(status().isOk());
		enviar(put("/api/plataforma/condominios/{id}/gateway", condominio), admin, """
				{"gateway": "SIMULADO", "ambiente": "SANDBOX", "chave": "chave-simulada"}""").andExpect(status().isOk());
		avulsa("Multa por barulho");
		processador.processar();
		mvc.perform(multipart("/api/documentos")
						.file(new MockMultipartFile("arquivo", "convencao.pdf", "application/pdf", "%PDF-1.7".getBytes()))
						.param("titulo", "Convenção do condomínio").param("categoria", "CONVENCAO").header("Authorization", sindico))
				.andExpect(status().isCreated());
		String salao = JsonPath.read(enviar(post("/api/espacos"), sindico, """
				{"nome": "Salão", "horarios": [{"nome": "Noite", "inicio": "18:00", "fim": "23:00"}]}""")
				.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
		enviar(post("/api/reservas"), sindico, """
				{"espacoId": "%s", "data": "%s", "horario": "Noite", "unidadeId": "%s"}"""
				.formatted(salao, cenario.hoje().plusDays(5), unidade)).andExpect(status().isCreated());

		assertThat(escrever(celularAna, "oi")).contains("Olá, Ana!", "1 – Meus débitos", "4 – Documentos", "responda SAIR");
		assertThat(escrever(celularAna, "Débitos")).contains("Multa por barulho (101): R$ 120,00, vence em", "responda 2");
		List<MensagemSimulada> segundaVia = respostas(celularAna, "2ª via");
		assertThat(segundaVia).hasSize(2);
		assertThat(segundaVia.get(0).texto()).contains("Multa por barulho", "Linha digitável", "próxima mensagem");
		assertThat(segundaVia.get(1).texto()).as("só o Pix, para copiar com um toque").isNotBlank().doesNotContain("Multa");
		assertThat(escrever(celularAna, "3")).contains("Salão, Noite (18h às 23h), 101", "/reservas");
		assertThat(escrever(celularAna, "documentos")).contains("D1 – Convenção do condomínio (Convenção)", "responda com o código");
		List<MensagemSimulada> arquivo = respostas(celularAna, "d1");
		assertThat(arquivo).singleElement().satisfies(m -> {
			assertThat(m.tipo()).isEqualTo("DOCUMENTO");
			assertThat(m.texto()).contains("convencao.pdf", "Convenção do condomínio");
		});
		assertThat(escrever(celularAna, "d9")).contains("Não achei o documento D9");
	}

	@Test
	void sairParaOsAvisosEVoltarLigaDeNovo() throws Exception {
		contratar(condominio);
		assertThat(escrever(celularAna, "SAIR")).contains("não vai mais receber avisos", "responda VOLTAR");
		mvc.perform(get("/api/notificacoes/preferencias").header("Authorization", tokenAna))
				.andExpect(jsonPath("$.grupos[?(@.whatsapp == true)]").isEmpty());
		avulsa("Multa por barulho");
		notificacoes(tokenAna, 1);
		entrega.entregarPendentes();
		assertThat(whatsapp.conversa(celularAna)).noneMatch(m -> m.tipo().equals("AVISO"));

		assertThat(escrever(celularAna, "voltar")).contains("volta a receber");
		mvc.perform(get("/api/notificacoes/preferencias").header("Authorization", tokenAna))
				.andExpect(jsonPath("$.grupos[?(@.whatsapp == false)]").isEmpty());
	}

	@Test
	void numeroSemONonoDigitoTambemEncontraAPessoa() throws Exception {
		contratar(condominio);
		String semONove = celularAna.substring(0, 4) + celularAna.substring(5);
		assertThat(escrever(semONove, "menu")).contains("Olá, Ana!");
	}

	@Test
	void quemNaoEstaNoCadastroNaoTemAcessoOuCujoCondominioNaoContratouNaoEAtendido() throws Exception {
		contratar(condominio);
		assertThat(escrever(celularNovo(), "oi")).contains("Não encontrei este número no cadastro");

		String celularSemLogin = celularNovo();
		cadastrar(condominio, sindico, "Caio Sem Login", null, celularSemLogin, unidade);
		assertThat(escrever(celularSemLogin, "1")).contains("Olá, Caio!", "ainda não tem acesso ao Condomix", "convite");

		UUID outro = cenario.condominio("Residencial Sem WhatsApp " + UUID.randomUUID());
		String sindicoDoOutro = cenario.token(cenario.comPapel(outro, Perfil.SINDICO));
		String unidadeDoOutro = JsonPath.read(enviar(post("/api/unidades"), sindicoDoOutro, """
				{"identificacao": "202", "tipo": "APARTAMENTO"}""").andReturn().getResponse().getContentAsString(), "$.id");
		String celularDoOutro = celularNovo();
		Usuario bia = cenario.usuario("bia");
		cenario.perfil(outro, bia, Perfil.MORADOR);
		cadastrar(outro, sindicoDoOutro, "Bia Moradora", bia, celularDoOutro, unidadeDoOutro);
		assertThat(escrever(celularDoOutro, "1")).contains("ainda não usa o atendimento do Condomix pelo WhatsApp");
	}

	@Test
	void outroCondominioNaoVeOsDebitosDeste() throws Exception {
		contratar(condominio);
		avulsa("Multa por barulho");
		UUID outro = cenario.condominio("Residencial Vizinho " + UUID.randomUUID());
		String sindicoDoOutro = cenario.token(cenario.comPapel(outro, Perfil.SINDICO));
		contratar(outro);
		String unidadeDoOutro = JsonPath.read(enviar(post("/api/unidades"), sindicoDoOutro, """
				{"identificacao": "202", "tipo": "APARTAMENTO"}""").andReturn().getResponse().getContentAsString(), "$.id");
		String celularDoOutro = celularNovo();
		Usuario bia = cenario.usuario("bia");
		cenario.perfil(outro, bia, Perfil.MORADOR);
		cadastrar(outro, sindicoDoOutro, "Bia Moradora", bia, celularDoOutro, unidadeDoOutro);

		assertThat(escrever(celularDoOutro, "1")).contains("Nada em aberto").doesNotContain("Multa por barulho");
		assertThat(escrever(celularAna, "1")).contains("Multa por barulho");
	}

	// ----- apoio -----

	private void contratar(UUID id) throws Exception {
		enviar(put("/api/plataforma/condominios/{id}/adicionais/{codigo}", id, "WHATSAPP"), admin, """
				{"contratado": true}""").andExpect(status().isOk());
	}

	/** Pessoa com celular (e login, se {@code usuario} vier), proprietária da unidade. */
	private String cadastrar(UUID id, String token, String nome, Usuario usuario, String celular, String unidadeId) throws Exception {
		String pessoa = cenario.pessoa(id, nome, usuario).getId().toString();
		enviar(put("/api/pessoas/{id}", pessoa), token, """
				{"nome": "%s", "telefone": "+%s"}""".formatted(nome, celular)).andExpect(status().isOk());
		enviar(post("/api/pessoas/{id}/vinculos", pessoa), token, """
				{"unidadeId": "%s", "tipo": "PROPRIETARIO"}""".formatted(unidadeId)).andExpect(status().isCreated());
		return pessoa;
	}

	private void avulsa(String descricao) throws Exception {
		enviar(post("/api/cobrancas"), sindico, """
				{"unidadeId": "%s", "tipo": "MULTA_DISCIPLINAR", "descricao": "%s", "valor": 120, "vencimento": "%s"}"""
				.formatted(unidade, descricao, cenario.hoje().plusDays(10))).andExpect(status().isCreated());
	}

	/** Escreve como se fosse o celular e devolve as respostas juntas, em texto. */
	private String escrever(String celular, String texto) {
		return String.join("\n", respostas(celular, texto).stream().map(MensagemSimulada::texto).toList());
	}

	private List<MensagemSimulada> respostas(String celular, String texto) {
		int antes = whatsapp.conversa(celular).size();
		atendimento.receber(celular, texto);
		var conversa = whatsapp.conversa(celular);
		return conversa.subList(antes, conversa.size());
	}

	private static String celularNovo() {
		return "55119" + (10_000_000 + ThreadLocalRandom.current().nextInt(89_999_999));
	}

	private void notificacoes(String token, int quantas) {
		await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
				mvc.perform(get("/api/notificacoes").header("Authorization", token)).andExpect(jsonPath("$", hasSize(quantas))));
	}

	private ResultActions enviar(MockHttpServletRequestBuilder pedido, String token, String corpo) throws Exception {
		return mvc.perform(pedido.contentType(MediaType.APPLICATION_JSON).content(corpo).header("Authorization", token));
	}

}
