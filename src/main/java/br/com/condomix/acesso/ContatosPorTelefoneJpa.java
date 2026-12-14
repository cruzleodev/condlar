package br.com.condomix.acesso;

import br.com.condomix.acesso.persistencia.PessoaRepository;
import br.com.condomix.acesso.persistencia.UsuarioRepository;
import br.com.condomix.compartilhado.TenantAtual;
import br.com.condomix.plataforma.ConsultaDeCondominios;
import br.com.condomix.plataforma.ResumoCondominio;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Sem {@code @Transactional} na classe: a leitura de todos os condomínios define o modo sistema antes da transação. */
@Component
class ContatosPorTelefoneJpa implements ContatosPorTelefone {

	private final PessoaRepository pessoas;

	private final UsuarioRepository usuarios;

	private final ConsultaDeCondominios condominios;

	private final TransactionTemplate transacao;

	ContatosPorTelefoneJpa(PessoaRepository pessoas, UsuarioRepository usuarios, ConsultaDeCondominios condominios,
			TransactionTemplate transacao) {
		this.pessoas = pessoas;
		this.usuarios = usuarios;
		this.condominios = condominios;
		this.transacao = transacao;
	}

	@Override
	public List<Contato> doTelefone(String telefone) {
		Set<String> numeros = variantes(telefone);
		if (numeros.isEmpty()) {
			return List.of();
		}
		List<Pessoa> encontradas = TenantAtual.comoSistema(() -> transacao.execute(s -> pessoas.findByTelefoneIn(numeros)));
		if (encontradas.isEmpty()) {
			return List.of();
		}
		Map<UUID, String> nomes = condominios.ativosEntre(encontradas.stream().map(Pessoa::getTenantId).collect(Collectors.toSet()))
				.stream().collect(Collectors.toMap(ResumoCondominio::id, ResumoCondominio::nome));
		Set<UUID> idsDeLogin = encontradas.stream().map(Pessoa::getUsuarioId).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
		Map<UUID, Usuario> logins = usuarios.findAllById(idsDeLogin).stream()
				.filter(u -> u.isAtivo() && !u.isBloqueado())
				.collect(Collectors.toMap(Usuario::getId, Function.identity()));
		return encontradas.stream()
				.filter(p -> nomes.containsKey(p.getTenantId()))
				.map(p -> new Contato(p.getTenantId(), nomes.get(p.getTenantId()), p.getId(), p.getNome(),
						p.getUsuarioId() != null && logins.containsKey(p.getUsuarioId()) ? p.getUsuarioId() : null))
				.toList();
	}

	/** O número como veio e, no Brasil, também com e sem o 9 depois do DDD (55 + DDD + 8 ou 9 dígitos). */
	static Set<String> variantes(String telefone) {
		String digitos = telefone == null ? "" : telefone.replaceAll("\\D", "");
		Set<String> numeros = new LinkedHashSet<>();
		if (digitos.isEmpty()) {
			return numeros;
		}
		numeros.add(digitos);
		if (digitos.startsWith("55") && digitos.length() == 12) {
			numeros.add(digitos.substring(0, 4) + "9" + digitos.substring(4));
		}
		else if (digitos.startsWith("55") && digitos.length() == 13 && digitos.charAt(4) == '9') {
			numeros.add(digitos.substring(0, 4) + digitos.substring(5));
		}
		return numeros;
	}

}
