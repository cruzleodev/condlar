package br.com.condomix.comunicacao.whatsapp;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Para não responder duas vezes a mesma mensagem: a Meta reenvia o aviso quando não recebe resposta a tempo.
 * Guarda só o id da mensagem (não o texto).
 */
@Component
public class MensagensJaRecebidas {

	private final JdbcClient banco;

	MensagensJaRecebidas(JdbcClient banco) {
		this.banco = banco;
	}

	/** Verdadeiro na primeira vez que o id aparece; falso se já tinha chegado. */
	public boolean primeiraVez(String idDaMensagem) {
		return banco.sql("insert into mensagem_recebida_whatsapp (id_da_mensagem) values (?) on conflict do nothing")
				.param(idDaMensagem).update() == 1;
	}

}
