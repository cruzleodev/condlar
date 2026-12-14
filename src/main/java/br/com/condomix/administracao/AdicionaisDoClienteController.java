package br.com.condomix.administracao;

import br.com.condomix.plataforma.AdicionaisDoCondominio;
import br.com.condomix.plataforma.AdicionaisDoCondominio.AdicionalDoCondominio;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Os adicionais (ex.: WhatsApp) de um cliente: o administrador contrata e cancela; o preço entra na fatura. */
@Tag(name = "Plataforma: condomínios")
@RestController
@RequestMapping("/api/plataforma/condominios/{id}/adicionais")
class AdicionaisDoClienteController {

	private final AdicionaisDoCondominio adicionais;

	AdicionaisDoClienteController(AdicionaisDoCondominio adicionais) {
		this.adicionais = adicionais;
	}

	record PedidoAdicional(@NotNull Boolean contratado) {
	}

	@Operation(summary = "Os adicionais à venda e se o cliente tem cada um", description = "preco: na periodicidade do plano base.")
	@GetMapping
	List<AdicionalDoCondominio> listar(@PathVariable UUID id) {
		return adicionais.doCondominio(id);
	}

	@Operation(summary = "Contratar ou cancelar um adicional", description = "Fica no histórico da assinatura.")
	@PutMapping("/{codigo}")
	List<AdicionalDoCondominio> definir(@PathVariable UUID id, @PathVariable String codigo,
			@Valid @RequestBody PedidoAdicional pedido, @AuthenticationPrincipal Jwt jwt) {
		return adicionais.definir(id, codigo, pedido.contratado(), UUID.fromString(jwt.getSubject()));
	}

}
