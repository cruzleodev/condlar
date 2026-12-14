package br.com.condomix.comunicacao.atendimento;

import br.com.condomix.acesso.ContatosPorTelefone;
import br.com.condomix.acesso.ContatosPorTelefone.Contato;
import br.com.condomix.comunicacao.whatsapp.MensageiroWhatsApp;
import br.com.condomix.plataforma.Modulo;
import br.com.condomix.plataforma.ModulosContratados;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

/**
 * O atendimento pelo WhatsApp: acha quem escreveu pelo celular do cadastro e responde o assunto (débitos, 2ª via,
 * reservas, documentos, parar os avisos) ou, se não entender, o menu. Só atende nos condomínios que contrataram o
 * WhatsApp e só quem tem acesso ao app. Não guarda a conversa: cada mensagem é respondida sozinha.
 */
@Service
public class AtendimentoPorWhatsApp {

	private final ContatosPorTelefone contatos;

	private final ModulosContratados modulos;

	private final ObjectProvider<MensageiroWhatsApp> mensageiro;

	private final List<AssuntoDoAtendimento> assuntos;

	AtendimentoPorWhatsApp(ContatosPorTelefone contatos, ModulosContratados modulos, ObjectProvider<MensageiroWhatsApp> mensageiro,
			List<AssuntoDoAtendimento> assuntos) {
		this.contatos = contatos;
		this.modulos = modulos;
		this.mensageiro = mensageiro;
		this.assuntos = assuntos.stream().sorted(Comparator.comparingInt(AssuntoDoAtendimento::ordem)).toList();
	}

	/** Responde a uma mensagem de texto recebida pelo WhatsApp. Sem o WhatsApp ligado, não faz nada. */
	public void receber(String telefone, String texto) {
		MensageiroWhatsApp whatsapp = mensageiro.getIfAvailable();
		if (whatsapp == null) {
			return;
		}
		List<Contato> cadastrados = contatos.doTelefone(telefone);
		List<Contato> comWhatsApp = cadastrados.stream().filter(c -> modulos.tem(c.condominioId(), Modulo.WHATSAPP)).toList();
		if (comWhatsApp.isEmpty()) {
			whatsapp.enviarTexto(telefone, cadastrados.isEmpty()
					? "Olá! Este é o atendimento do Condomix. Não encontrei este número no cadastro de nenhum condomínio. "
							+ "Peça ao síndico para cadastrar o seu celular."
					: "Olá! O seu condomínio ainda não usa o atendimento do Condomix pelo WhatsApp. Use o app do Condomix.");
			return;
		}
		List<Contato> comAcesso = comWhatsApp.stream().filter(c -> c.usuarioId() != null).toList();
		if (comAcesso.isEmpty()) {
			Contato contato = comWhatsApp.getFirst();
			whatsapp.enviarTexto(telefone, "Olá, " + primeiroNome(contato.nome()) + "! Você está no cadastro do " + contato.condominio()
					+ ", mas ainda não tem acesso ao Condomix. Peça o convite ao síndico; depois, é só escrever de novo.");
			return;
		}
		Conversa conversa = new Conversa(telefone, texto, comAcesso, whatsapp);
		assuntos.stream().filter(a -> a.entende(conversa.mensagem())).findFirst()
				.ifPresentOrElse(a -> a.atender(conversa), () -> menu(conversa));
	}

	private static void menu(Conversa conversa) {
		Contato primeiro = conversa.contatos().getFirst();
		String onde = conversa.contatos().size() == 1 ? " do " + primeiro.condominio() : "";
		conversa.responder("Olá, " + primeiroNome(primeiro.nome()) + "! Este é o atendimento do Condomix" + onde + ". "
				+ "Responda com o número:\n\n1 – Meus débitos\n2 – 2ª via e Pix\n3 – Minhas reservas\n4 – Documentos\n\n"
				+ "Para não receber avisos por aqui, responda SAIR.");
	}

	private static String primeiroNome(String nome) {
		return nome == null || nome.isBlank() ? "" : nome.strip().split("\\s+")[0];
	}

}
