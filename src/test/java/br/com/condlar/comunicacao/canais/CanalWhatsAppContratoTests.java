package br.com.condlar.comunicacao.canais;

import br.com.condlar.acesso.DestinatariosDeNotificacoes.Destinatario;
import br.com.condlar.comunicacao.aplicacao.PropriedadesDasNotificacoes;
import br.com.condlar.comunicacao.dominio.Canal;
import br.com.condlar.comunicacao.whatsapp.DisponibilidadeDoWhatsApp;
import br.com.condlar.comunicacao.whatsapp.MensageiroWhatsApp;
import br.com.condlar.comunicacao.whatsapp.simulado.MensageiroSimulado;
import br.com.condlar.compartilhado.TenantAtual;
import br.com.condlar.plataforma.Modulo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

import java.time.Clock;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** O WhatsApp cumpre o contrato dos canais, com o mensageiro simulado, num condomínio que contratou o adicional. */
class CanalWhatsAppContratoTests extends CanalDeNotificacaoContrato {

	private static final UUID CONDOMINIO = UUID.randomUUID();

	private final MensageiroSimulado simulado = new MensageiroSimulado(Clock.systemUTC());

	private boolean contratou = true;

	private final CanalWhatsApp whatsapp;

	CanalWhatsAppContratoTests() {
		var fabrica = new DefaultListableBeanFactory();
		fabrica.registerSingleton("mensageiro", simulado);
		var disponibilidade = new DisponibilidadeDoWhatsApp(fabrica.getBeanProvider(MensageiroWhatsApp.class),
				(condominio, modulo) -> contratou && condominio.equals(CONDOMINIO) && modulo == Modulo.WHATSAPP);
		whatsapp = new CanalWhatsApp(fabrica.getBeanProvider(MensageiroWhatsApp.class), disponibilidade,
				new PropriedadesDasNotificacoes("https://app.condlar.com.br", null, null, null));
	}

	/** O canal sempre roda dentro de um condomínio (a central e a entrega definem o tenant antes). */
	@Override
	protected CanalDeNotificacao canal() {
		return new CanalDeNotificacao() {
			@Override
			public Canal canal() {
				return whatsapp.canal();
			}

			@Override
			public boolean disponivel() {
				return TenantAtual.executarComo(CONDOMINIO, whatsapp::disponivel);
			}

			@Override
			public boolean entregar(ConteudoDaNotificacao conteudo, Destinatario destinatario) {
				return TenantAtual.executarComo(CONDOMINIO, () -> whatsapp.entregar(conteudo, destinatario));
			}
		};
	}

	@Override
	protected void provedorForaDoAr() {
		simulado.simularForaDoAr(true);
	}

	@Override
	protected String entregue() {
		return simulado.conversa(ANA.telefone()).stream().map(MensageiroSimulado.MensagemSimulada::texto).collect(Collectors.joining("\n"));
	}

	@Test
	void semOAdicionalOuSemCelularNaoEntrega() {
		assertThat(whatsapp.disponivel()).as("fora de um condomínio").isFalse();
		contratou = false;
		assertThat(canal().disponivel()).as("sem o adicional").isFalse();
		var semCelular = new Destinatario(UUID.randomUUID(), "bia@teste.com", "Bia", null);
		assertThat(canal().entregar(CONTEUDO, semCelular)).isFalse();
		assertThat(entregue()).as("nada saiu").isEmpty();
		contratou = true;
		canal().entregar(CONTEUDO, ANA);
		assertThat(entregue()).contains("https://app.condlar.com.br/reservas", "responda SAIR");
	}

}
