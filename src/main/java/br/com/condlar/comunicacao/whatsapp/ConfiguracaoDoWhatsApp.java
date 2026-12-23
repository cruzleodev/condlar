package br.com.condlar.comunicacao.whatsapp;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(PropriedadesDoWhatsApp.class)
class ConfiguracaoDoWhatsApp {
}
