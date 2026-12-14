package br.com.condomix.plataforma;

import java.util.UUID;

/** Se um condomínio pode usar um módulo adicional (ex.: WhatsApp). Só leitura, para os outros módulos (SOLID: I). */
public interface ModulosContratados {

	/** Verdadeiro se o condomínio está ativo e tem o adicional com o módulo contratado. */
	boolean tem(UUID condominioId, Modulo modulo);

}
