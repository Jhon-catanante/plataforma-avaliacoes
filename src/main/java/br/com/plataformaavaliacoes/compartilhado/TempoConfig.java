package br.com.plataformaavaliacoes.compartilhado;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Fonte única de tempo da aplicação. Regras de prazo (RN-07, RN-08) devem depender de {@link Clock}
 * injetado, nunca de {@code Instant.now()} direto, para permitir testes com relógio fixo.
 */
@Configuration(proxyBeanMethods = false)
class TempoConfig {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
