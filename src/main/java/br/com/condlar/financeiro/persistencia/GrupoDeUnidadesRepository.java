package br.com.condlar.financeiro.persistencia;

import br.com.condlar.financeiro.dominio.GrupoDeUnidades;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface GrupoDeUnidadesRepository extends JpaRepository<GrupoDeUnidades, UUID> {
}
