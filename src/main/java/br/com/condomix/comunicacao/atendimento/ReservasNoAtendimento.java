package br.com.condomix.comunicacao.atendimento;

import br.com.condomix.comunicacao.aplicacao.PropriedadesDasNotificacoes;
import br.com.condomix.compartilhado.FormatoBrasileiro;
import br.com.condomix.reservas.ReservasParaAtendimento;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/** "3" ou "reservas": as próximas reservas das unidades da pessoa. Reservar continua no app. */
@Component
class ReservasNoAtendimento implements AssuntoDoAtendimento {

	private final ReservasParaAtendimento reservas;

	private final PropriedadesDasNotificacoes propriedades;

	ReservasNoAtendimento(ReservasParaAtendimento reservas, PropriedadesDasNotificacoes propriedades) {
		this.reservas = reservas;
		this.propriedades = propriedades;
	}

	@Override
	public boolean entende(String mensagem) {
		return mensagem.equals("3") || mensagem.contains("reserva");
	}

	@Override
	public void atender(Conversa conversa) {
		conversa.responder(conversa.porCondominio(contato -> {
			var proximas = reservas.proximas(contato.usuarioId());
			if (proximas.isEmpty()) {
				return "Nenhuma reserva marcada.";
			}
			return proximas.stream()
					.map(r -> "• " + FormatoBrasileiro.diaDaSemana(r.data()) + ": "
							+ r.espaco() + ", " + r.periodo() + " (" + FormatoBrasileiro.hora(r.inicio()) + " às "
							+ FormatoBrasileiro.hora(r.fim()) + "), " + r.unidade())
					.collect(Collectors.joining("\n"));
		}) + "\n\nPara reservar, use o app: " + propriedades.enderecoDoApp() + "/reservas");
	}

}
