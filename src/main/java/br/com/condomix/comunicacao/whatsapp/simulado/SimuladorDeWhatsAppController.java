package br.com.condomix.comunicacao.whatsapp.simulado;

import br.com.condomix.comunicacao.atendimento.AtendimentoPorWhatsApp;
import br.com.condomix.comunicacao.whatsapp.simulado.MensageiroSimulado.MensagemSimulada;
import br.com.condomix.compartilhado.RegraDeNegocioException;
import br.com.condomix.compartilhado.TelefoneBrasileiro;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Tela de testes do WhatsApp simulado (só o administrador da plataforma): a pessoa "escreve" de um celular e vê o
 * que o Condomix respondeu, e os avisos que saíram para ele. Só existe com {@code condomix.whatsapp.provedor=simulado}.
 */
@Tag(name = "Plataforma: WhatsApp simulado")
@RestController
@RequestMapping("/api/plataforma/whatsapp/simulador")
@ConditionalOnProperty(name = "condomix.whatsapp.provedor", havingValue = "simulado")
class SimuladorDeWhatsAppController {

	private final MensageiroSimulado simulado;

	private final AtendimentoPorWhatsApp atendimento;

	SimuladorDeWhatsAppController(MensageiroSimulado simulado, AtendimentoPorWhatsApp atendimento) {
		this.simulado = simulado;
		this.atendimento = atendimento;
	}

	record ConversasSimuladas(List<String> telefones) {
	}

	record PedidoMensagemSimulada(@NotBlank @Size(max = 1000) String texto) {
	}

	@Operation(summary = "Os celulares com mensagens no WhatsApp simulado, do mais recente para o mais antigo")
	@GetMapping
	ConversasSimuladas conversas() {
		return new ConversasSimuladas(simulado.telefones());
	}

	@Operation(summary = "A conversa com um celular (avisos e atendimento)")
	@GetMapping("/{telefone}")
	List<MensagemSimulada> conversa(@PathVariable String telefone) {
		return simulado.conversa(normalizar(telefone));
	}

	@Operation(summary = "Escrever para o Condomix como se fosse esse celular", description = "Devolve a conversa com a resposta.")
	@PostMapping("/{telefone}")
	List<MensagemSimulada> escrever(@PathVariable String telefone, @Valid @RequestBody PedidoMensagemSimulada pedido) {
		String numero = normalizar(telefone);
		simulado.recebida(numero, pedido.texto());
		atendimento.receber(numero, pedido.texto());
		return simulado.conversa(numero);
	}

	private static String normalizar(String telefone) {
		try {
			return TelefoneBrasileiro.normalizar(telefone);
		}
		catch (IllegalArgumentException e) {
			throw RegraDeNegocioException.invalido(e.getMessage());
		}
	}

}
