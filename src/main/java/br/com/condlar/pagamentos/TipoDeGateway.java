package br.com.condlar.pagamentos;

/** Os gateways de pagamento disponíveis. Cada um tem a sua implementação de {@link GatewayDePagamento}. */
public enum TipoDeGateway {

	ASAAS,

	/** Boleto e Pix de mentira, para desenvolvimento e testes (só com {@code condlar.gateway.simulado=true}). */
	SIMULADO

}
