package br.com.condlar.comunicacao.whatsapp.simulado;

import br.com.condlar.comunicacao.whatsapp.MensageiroWhatsApp;
import br.com.condlar.comunicacao.whatsapp.MensageiroWhatsAppContrato;

import java.time.Clock;
import java.util.stream.Collectors;

class MensageiroSimuladoContratoTests extends MensageiroWhatsAppContrato {

	private final MensageiroSimulado simulado = new MensageiroSimulado(Clock.systemUTC());

	@Override
	protected MensageiroWhatsApp mensageiro() {
		return simulado;
	}

	@Override
	protected String enviado() {
		return simulado.conversa(TELEFONE).stream().map(MensageiroSimulado.MensagemSimulada::texto).collect(Collectors.joining("\n"));
	}

	@Override
	protected void provedorForaDoAr() {
		simulado.simularForaDoAr(true);
	}

}
