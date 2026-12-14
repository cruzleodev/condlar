package br.com.condomix.reservas;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

/** As próximas reservas das unidades de uma pessoa, para o atendimento pelo WhatsApp (SOLID: I). */
public interface ReservasParaAtendimento {

	/** Confirmadas, de hoje em diante, da mais próxima para a mais distante. */
	List<ProximaReserva> proximas(UUID usuarioId);

	record ProximaReserva(String espaco, String unidade, LocalDate data, String periodo, LocalTime inicio, LocalTime fim) {
	}

}
