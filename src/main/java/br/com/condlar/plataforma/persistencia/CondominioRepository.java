package br.com.condlar.plataforma.persistencia;

import br.com.condlar.plataforma.Condominio;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface CondominioRepository extends JpaRepository<Condominio, UUID> {

	boolean existsByCnpjAndIdNot(String cnpj, UUID id);

}
