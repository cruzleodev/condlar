package br.com.condomix.plataforma.persistencia;

import br.com.condomix.plataforma.Assinatura;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface AssinaturaRepository extends JpaRepository<Assinatura, UUID> {

	List<Assinatura> findByTenantId(UUID tenantId);

	/** Assinaturas não canceladas de planos base (uma por condomínio), com o plano carregado. */
	@Query("""
			select a from Assinatura a join fetch a.plano p
			where a.status <> br.com.condomix.plataforma.StatusAssinatura.CANCELADA
			  and p.tipo = br.com.condomix.plataforma.TipoPlano.BASE
			""")
	List<Assinatura> vigentesDePlanoBase();

	/** Assinaturas não canceladas de adicionais (ex.: WhatsApp), com o plano carregado. */
	@Query("""
			select a from Assinatura a join fetch a.plano p
			where a.status <> br.com.condomix.plataforma.StatusAssinatura.CANCELADA
			  and p.tipo = br.com.condomix.plataforma.TipoPlano.ADICIONAL
			""")
	List<Assinatura> vigentesDeAdicionais();

	/**
	 * Se o condomínio está ativo e tem um adicional vigente com o módulo. SQL puro, com o condomínio explícito: é
	 * chamado de dentro de transações de outros módulos, já com o condomínio definido, sem trocar de tenant.
	 */
	@Query(value = """
			select exists (
			  select 1 from assinatura a
			  join plano p on p.id = a.plano_id
			  join plano_modulo m on m.plano_id = p.id
			  join condominio c on c.id = a.tenant_id
			  where a.tenant_id = :condominioId and a.status <> 'CANCELADA' and p.tipo = 'ADICIONAL'
			    and m.modulo = :modulo and c.ativo)
			""", nativeQuery = true)
	boolean temAdicionalComModulo(UUID condominioId, String modulo);

	/** Testes grátis com prazo que já chegou. */
	@Query("""
			select a from Assinatura a
			where a.status = br.com.condomix.plataforma.StatusAssinatura.TESTE
			  and a.fimDoTeste <= :hoje
			""")
	List<Assinatura> testesVencidos(LocalDate hoje);

}
