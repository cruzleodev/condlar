package br.com.condomix.acesso;

import java.util.List;
import java.util.UUID;

/**
 * Quem tem um celular no cadastro, em todos os condomínios, para o atendimento pelo WhatsApp saber quem escreveu
 * (SOLID: I). Como no login, é uma leitura do sistema; o que vem depois roda dentro de cada condomínio.
 */
public interface ContatosPorTelefone {

	/**
	 * As pessoas com este celular em condomínios ativos. Aceita o número com ou sem o 9 depois do DDD, porque o
	 * WhatsApp às vezes manda sem.
	 */
	List<Contato> doTelefone(String telefone);

	/** @param usuarioId o login da pessoa; vazio se ela não tem acesso ao app (ou o login está bloqueado) */
	record Contato(UUID condominioId, String condominio, UUID pessoaId, String nome, UUID usuarioId) {
	}

}
