package com.biblioteca.config;

import java.time.Clock;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@EnableConfigurationProperties({RegrasEmprestimo.class, RegrasReserva.class})
public class AppConfig {

    /** Relógio injetável: nos testes dá para trocar por um relógio fixo. */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
