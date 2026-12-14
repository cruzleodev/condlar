package br.com.condomix.financeiro.aplicacao;

import br.com.condomix.financeiro.DebitosParaAtendimento;
import br.com.condomix.financeiro.dominio.SituacaoDoBoleto;
import br.com.condomix.financeiro.dominio.StatusCobranca;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
class DebitosParaAtendimentoService implements DebitosParaAtendimento {

	private final ConsultaDeCobrancas consulta;

	DebitosParaAtendimentoService(ConsultaDeCobrancas consulta) {
		this.consulta = consulta;
	}

	@Override
	public List<DebitoEmAberto> emAberto(UUID usuarioId) {
		return consulta.doUsuario(usuarioId).stream()
				.filter(c -> c.cobranca().getStatus() == StatusCobranca.ABERTA)
				.sorted(Comparator.comparing(c -> c.cobranca().getVencimento()))
				.map(c -> {
					var boleto = c.boleto() != null && c.boleto().getSituacao() == SituacaoDoBoleto.EMITIDO ? c.boleto() : null;
					return new DebitoEmAberto(c.cobranca().getDescricao(), c.unidade(), c.cobranca().getVencimento(),
							c.encargos().total(), c.vencida(),
							boleto == null ? null : boleto.getPixCopiaECola(),
							boleto == null ? null : boleto.getLinhaDigitavel(),
							boleto == null ? null : boleto.getUrl());
				})
				.toList();
	}

}
