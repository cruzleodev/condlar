package br.com.condlar.comunicacao.whatsapp;

import br.com.condlar.compartilhado.TenantAtual;
import br.com.condlar.plataforma.Modulo;
import br.com.condlar.plataforma.ModulosContratados;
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
