package br.com.condomix.comunicacao.whatsapp;

import br.com.condomix.compartilhado.TenantAtual;
import br.com.condomix.plataforma.Modulo;
import br.com.condomix.plataforma.ModulosContratados;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/** Se dá para usar o WhatsApp no condomínio atual: ligado nesta instalação e com o adicional contratado. */
@Component
public class DisponibilidadeDoWhatsApp {

	private final ObjectProvider<MensageiroWhatsApp> mensageiro;

	private final ModulosContratados modulos;

	public DisponibilidadeDoWhatsApp(ObjectProvider<MensageiroWhatsApp> mensageiro, ModulosContratados modulos) {
		this.mensageiro = mensageiro;
		this.modulos = modulos;
	}

	public boolean noCondominioAtual() {
		return mensageiro.getIfAvailable() != null
				&& TenantAtual.id().map(condominio -> modulos.tem(condominio, Modulo.WHATSAPP)).orElse(false);
	}

}
