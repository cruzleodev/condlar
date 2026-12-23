package br.com.condlar.comunicacao.persistencia;

import br.com.condlar.comunicacao.dominio.ChavesDoPush;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChavesDoPushRepository extends JpaRepository<ChavesDoPush, Integer> {
}
