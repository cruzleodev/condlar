package br.com.condlar.plataforma.persistencia;

import br.com.condlar.compartilhado.NaoEncontradoException;
import br.com.condlar.compartilhado.RegraDeNegocioException;
import br.com.condlar.compartilhado.TenantAtual;
import br.com.condlar.plataforma.AdicionaisDoCondominio;
import br.com.condlar.plataforma.Assinatura;
import br.com.condlar.plataforma.Condominio;
import br.com.condlar.plataforma.Modulo;
import br.com.condlar.plataforma.ModulosContratados;
import br.com.condlar.plataforma.Periodicidade;
import br.com.condlar.plataforma.Plano;
import br.com.condlar.plataforma.StatusAssinatura;
import br.com.condlar.plataforma.TipoDeEventoDaAssinatura;
import br.com.condlar.plataforma.TipoPlano;
import br.com.condlar.plataforma.historico.EventoDeAssinatura;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Adicionais contratados: cada um é uma assinatura do plano adicional, ao lado da assinatura do plano base.
 * Sem {@code @Transactional} na classe: o condomínio é definido antes da transação.
 */
@Component
class AdicionaisDoCondominioJpa implements AdicionaisDoCondominio, ModulosContratados {

	private final CondominioRepository condominios;

	private final PlanoRepository planos;

	private final AssinaturaRepository assinaturas;

	private final EventoDeAssinaturaRepository historico;

	private final TransactionTemplate transacao;

	private final Clock relogio;

	AdicionaisDoCondominioJpa(CondominioRepository condominios, PlanoRepository planos, AssinaturaRepository assinaturas,
			EventoDeAssinaturaRepository historico, TransactionTemplate transacao, Clock relogio) {
		this.condominios = condominios;
		this.planos = planos;
		this.assinaturas = assinaturas;
		this.historico = historico;
		this.transacao = transacao;
		this.relogio = relogio;
	}

	@Override
	public boolean tem(UUID condominioId, Modulo modulo) {
		return assinaturas.temAdicionalComModulo(condominioId, modulo.name());
	}

	@Override
	public List<AdicionalDoCondominio> doCondominio(UUID condominioId) {
		buscar(condominioId);
		return TenantAtual.executarComo(condominioId, () -> transacao.execute(s -> {
			List<Assinatura> vigentes = assinaturas.vigentesDeAdicionais();
			Periodicidade periodicidade = assinaturas.vigentesDePlanoBase().stream().findFirst()
					.map(Assinatura::getPeriodicidade).orElse(Periodicidade.MENSAL);
			return planos.findAll().stream()
					.filter(p -> p.getTipo() == TipoPlano.ADICIONAL && p.isAtivo())
					.map(p -> new AdicionalDoCondominio(p.getCodigo(), p.getNome(), p.getDescricao(),
							vigentes.stream().anyMatch(a -> a.getPlano().getId().equals(p.getId())), periodicidade.precoDe(p)))
					.toList();
		}));
	}

	@Override
	public List<AdicionalDoCondominio> definir(UUID condominioId, String codigoDoAdicional, boolean contratado, UUID feitoPor) {
		Condominio condominio = buscar(condominioId);
		TenantAtual.executarComo(condominioId, () -> {
			transacao.executeWithoutResult(s -> {
				Plano plano = planos.findByCodigo(codigoDoAdicional)
						.filter(p -> p.isAtivo() && p.getTipo() == TipoPlano.ADICIONAL)
						.orElseThrow(() -> RegraDeNegocioException.invalido("Adicional inexistente: " + codigoDoAdicional));
				Optional<Assinatura> atual = assinaturas.vigentesDeAdicionais().stream()
						.filter(a -> a.getPlano().getId().equals(plano.getId())).findFirst();
				LocalDate hoje = LocalDate.now(relogio);
				if (contratado && atual.isEmpty()) {
					Assinatura base = assinaturas.vigentesDePlanoBase().stream().findFirst()
							.orElseThrow(() -> RegraDeNegocioException.conflito("O cliente não tem um plano base vigente"));
					Assinatura nova = assinaturas.save(new Assinatura(condominio, plano, base.getPeriodicidade(),
							StatusAssinatura.ATIVA, hoje));
					registrar(condominioId, TipoDeEventoDaAssinatura.ADICIONAL_CONTRATADO, nova, feitoPor);
				}
				else if (!contratado && atual.isPresent()) {
					atual.get().cancelar(hoje);
					registrar(condominioId, TipoDeEventoDaAssinatura.ADICIONAL_CANCELADO, atual.get(), feitoPor);
				}
			});
			return null;
		});
		return doCondominio(condominioId);
	}

	private void registrar(UUID condominioId, TipoDeEventoDaAssinatura tipo, Assinatura assinatura, UUID feitoPor) {
		historico.save(EventoDeAssinatura.daAssinatura(condominioId, Instant.now(relogio), tipo, assinatura, feitoPor));
	}

	private Condominio buscar(UUID condominioId) {
		return condominios.findById(condominioId).orElseThrow(() -> new NaoEncontradoException("Condomínio não encontrado"));
	}

}
