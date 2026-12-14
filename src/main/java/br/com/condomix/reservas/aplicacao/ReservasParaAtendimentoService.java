package br.com.condomix.reservas.aplicacao;

import br.com.condomix.reservas.ReservasParaAtendimento;
import br.com.condomix.reservas.dominio.SituacaoDaReserva;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
class ReservasParaAtendimentoService implements ReservasParaAtendimento {

	private final ConsultaDeReservas consulta;

	private final Clock relogio;

	ReservasParaAtendimentoService(ConsultaDeReservas consulta, Clock relogio) {
		this.consulta = consulta;
		this.relogio = relogio;
	}

	@Override
	public List<ProximaReserva> proximas(UUID usuarioId) {
		LocalDate hoje = LocalDate.now(relogio);
		return consulta.minhas(usuarioId).stream()
				.filter(r -> r.reserva().getSituacao() == SituacaoDaReserva.CONFIRMADA && !r.reserva().getData().isBefore(hoje))
				.map(r -> new ProximaReserva(r.espaco(), r.unidade(), r.reserva().getData(), r.reserva().getPeriodo(),
						r.reserva().getInicio(), r.reserva().getFim()))
				.toList();
	}

}
