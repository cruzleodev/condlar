package br.com.condomix.financeiro;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Os débitos em aberto de uma pessoa, para o atendimento pelo WhatsApp (SOLID: I). As mesmas cobranças de
 * "Meus débitos" (proprietário, inquilino e morador), no condomínio atual.
 */
public interface DebitosParaAtendimento {

	/** Em aberto, do vencimento mais antigo para o mais novo. */
	List<DebitoEmAberto> emAberto(UUID usuarioId);

	/**
	 * @param valor            já com multa e juros até hoje
	 * @param pixCopiaECola    vazio sem boleto emitido no gateway
	 * @param linhaDigitavel   vazio sem boleto
	 * @param urlDoBoleto      o PDF do boleto, vazio sem boleto
	 */
	record DebitoEmAberto(String descricao, String unidade, LocalDate vencimento, BigDecimal valor, boolean vencida,
			String pixCopiaECola, String linhaDigitavel, String urlDoBoleto) {
	}

}
