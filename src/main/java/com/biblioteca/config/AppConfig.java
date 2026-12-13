package com.biblioteca.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    /** Relógio injetável: nos testes dá para trocar por um relógio fixo. */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
