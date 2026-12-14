package br.com.condomix.plataforma.persistencia;

import br.com.condomix.compartilhado.NaoEncontradoException;
import br.com.condomix.compartilhado.TenantAtual;
import br.com.condomix.plataforma.Assinatura;
import br.com.condomix.plataforma.AssinaturasParaFaturamento;
import br.com.condomix.plataforma.Condominio;
import br.com.condomix.plataforma.MotivoDaSuspensao;
import br.com.condomix.plataforma.StatusAssinatura;
import br.com.condomix.plataforma.TipoDeEventoDaAssinatura;
import br.com.condomix.plataforma.historico.EventoDeAssinatura;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Sem {@code @Transactional} na classe: as leituras de todos os condomínios rodam em modo sistema e as mudanças
 * dentro de cada condomínio; nos dois casos o tenant é definido antes da transação.
 */
@Component
class AssinaturasParaFaturamentoJpa implements AssinaturasParaFaturamento {

	private final CondominioRepository condominios;

	private final AssinaturaRepository assinaturas;

	private final EventoDeAssinaturaRepository historico;

	private final TransactionTemplate transacao;

	private final Clock relogio;

	AssinaturasParaFaturamentoJpa(CondominioRepository condominios, AssinaturaRepository assinaturas,
			EventoDeAssinaturaRepository historico, TransactionTemplate transacao, Clock relogio) {
		this.condominios = condominios;
		this.assinaturas = assinaturas;
		this.historico = historico;
		this.transacao = transacao;
		this.relogio = relogio;
	}

	@Override
	public int encerrarTestesVencidos(LocalDate hoje) {
		List<UUID> vencidos = TenantAtual.comoSistema(() -> transacao.execute(s -> assinaturas.testesVencidos(hoje)
				.stream().map(Assinatura::getTenantId).toList()));
		int encerrados = 0;
		for (UUID condominio : vencidos) {
			Boolean encerrou = TenantAtual.executarComo(condominio, () -> transacao.execute(s -> {
				Assinatura assinatura = assinaturas.vigentesDePlanoBase().stream().findFirst().orElse(null);
				if (assinatura == null || !assinatura.encerrarTesteSeVenceu(hoje)) {
					return false;
				}
				historico.save(EventoDeAssinatura.daAssinatura(condominio, Instant.now(relogio),
						TipoDeEventoDaAssinatura.FIM_DO_TESTE, assinatura, null));
				return true;
			}));
			encerrados += Boolean.TRUE.equals(encerrou) ? 1 : 0;
		}
		return encerrados;
	}

	@Override
	public List<AssinaturaCobravel> cobraveis() {
		return TenantAtual.comoSistema(() -> transacao.execute(s -> {
			Map<UUID, Condominio> ativos = condominios.findAll().stream().filter(Condominio::isAtivo)
					.collect(Collectors.toMap(Condominio::getId, Function.identity()));
			Map<UUID, List<Assinatura>> adicionais = assinaturas.vigentesDeAdicionais().stream()
					.collect(Collectors.groupingBy(Assinatura::getTenantId));
			return assinaturas.vigentesDePlanoBase().stream()
					.filter(a -> a.getStatus() == StatusAssinatura.ATIVA && ativos.containsKey(a.getTenantId()))
					.map(a -> {
						List<Assinatura> extras = adicionais.getOrDefault(a.getTenantId(), List.of());
						return new AssinaturaCobravel(a.getTenantId(), a.getPlano().getId(), nomeComAdicionais(a, extras),
								a.getPeriodicidade(), precoComAdicionais(a, extras));
					})
					.toList();
		}));
	}

	@Override
	public Optional<AssinaturaDoCliente> doCondominio(UUID condominioId) {
		Condominio condominio = buscar(condominioId);
		return TenantAtual.executarComo(condominioId, () -> transacao.execute(s -> {
			List<Assinatura> extras = assinaturas.vigentesDeAdicionais();
			return assinaturas.vigentesDePlanoBase().stream().findFirst()
					.map(a -> new AssinaturaDoCliente(nomeComAdicionais(a, extras), a.getPeriodicidade(), a.getStatus(),
							a.getFimDoTeste(), precoComAdicionais(a, extras), condominio.isAtivo(),
							condominio.getMotivoSuspensao()));
		}));
	}

	@Override
	public PagadorDaAssinatura pagador(UUID condominioId) {
		Condominio c = buscar(condominioId);
		return new PagadorDaAssinatura(c.getId(), c.getNome(), c.getCnpj(), c.getEmail());
	}

	@Override
	public boolean suspenderPorFaltaDePagamento(UUID condominioId) {
		return Boolean.TRUE.equals(transacao.execute(s -> {
			Condominio condominio = buscar(condominioId);
			if (!condominio.isAtivo()) {
				return false;
			}
			condominio.suspender(MotivoDaSuspensao.FALTA_DE_PAGAMENTO);
			historico.save(EventoDeAssinatura.doAcesso(condominioId, Instant.now(relogio),
					TipoDeEventoDaAssinatura.SUSPENSAO_POR_FALTA_DE_PAGAMENTO, null));
			return true;
		}));
	}

	@Override
	public boolean reativarAposPagamento(UUID condominioId) {
		return Boolean.TRUE.equals(transacao.execute(s -> {
			Condominio condominio = buscar(condominioId);
			if (!condominio.isSuspensoPorFaltaDePagamento()) {
				return false;
			}
			condominio.reativar();
			historico.save(EventoDeAssinatura.doAcesso(condominioId, Instant.now(relogio),
					TipoDeEventoDaAssinatura.REATIVACAO_APOS_PAGAMENTO, null));
			return true;
		}));
	}

	@Override
	public List<TesteTerminando> testesTerminandoEm(LocalDate fimDoTeste) {
		return TenantAtual.comoSistema(() -> transacao.execute(s -> assinaturas.testesVencidos(fimDoTeste).stream()
				.filter(a -> fimDoTeste.equals(a.getFimDoTeste()))
				.map(a -> new TesteTerminando(a.getTenantId(), a.getPlano().getNome(), a.getPeriodicidade(),
						a.getPeriodicidade().precoDe(a.getPlano()), a.getFimDoTeste()))
				.toList()));
	}

	private Condominio buscar(UUID condominioId) {
		return condominios.findById(condominioId).orElseThrow(() -> new NaoEncontradoException("Condomínio não encontrado"));
	}

	/** "Completo + WhatsApp": o plano base e os adicionais contratados, como aparecem na fatura. */
	private static String nomeComAdicionais(Assinatura base, List<Assinatura> adicionais) {
		StringBuilder nome = new StringBuilder(base.getPlano().getNome());
		adicionais.forEach(a -> nome.append(" + ").append(a.getPlano().getNome()));
		return nome.toString();
	}

	/**
	 * O preço do plano base mais o dos adicionais, na periodicidade do plano base. Vazio se o plano base não tem preço;
	 * adicional sem preço definido não soma nada.
	 */
	private static BigDecimal precoComAdicionais(Assinatura base, List<Assinatura> adicionais) {
		BigDecimal preco = base.getPeriodicidade().precoDe(base.getPlano());
		if (preco == null) {
			return null;
		}
		for (Assinatura adicional : adicionais) {
			BigDecimal extra = base.getPeriodicidade().precoDe(adicional.getPlano());
			if (extra != null) {
				preco = preco.add(extra);
			}
		}
		return preco;
	}

}
