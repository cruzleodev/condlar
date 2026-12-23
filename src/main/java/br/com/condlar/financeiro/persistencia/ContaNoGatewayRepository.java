package br.com.condlar.financeiro.persistencia;

import br.com.condlar.financeiro.dominio.ContaNoGateway;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface ContaNoGatewayRepository extends JpaRepository<ContaNoGateway, UUID> {

	/** A do condomínio atual (uma por condomínio). */
	@Query("select c from ContaNoGateway c")
	Optional<ContaNoGateway> doCondominio();

}
