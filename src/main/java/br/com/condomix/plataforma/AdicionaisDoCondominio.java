package br.com.condomix.plataforma;

import java.util.List;
import java.util.UUID;

/**
 * Os adicionais (ex.: WhatsApp) contratados por um condomínio, mantidos pelo administrador da plataforma. O preço de
 * cada adicional, na periodicidade do plano base, entra na fatura da assinatura.
 */
public interface AdicionaisDoCondominio {

	/** Os adicionais à venda e se o condomínio tem cada um. */
	List<AdicionalDoCondominio> doCondominio(UUID condominioId);

	/** @param feitoPor quem contratou ou cancelou (vai para o histórico) */
	List<AdicionalDoCondominio> definir(UUID condominioId, String codigoDoAdicional, boolean contratado, UUID feitoPor);

	/** @param preco na periodicidade do plano base; vazio se o administrador ainda não definiu */
	record AdicionalDoCondominio(String codigo, String nome, String descricao, boolean contratado,
			java.math.BigDecimal preco) {
	}

}
