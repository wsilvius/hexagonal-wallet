package com.btg.infrastructure.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;

@Slf4j
@Configuration
public class ConnectionTest {

    @Bean
    CommandLineRunner testConnections(R2dbcEntityTemplate template) {
        return args -> template.getDatabaseClient().sql("SELECT 1").fetch().one()
                .subscribe(
                        res -> log.info("✅ CONECTADO A POSTGRES: {}", res),
                        err -> log.info("❌ ERROR EN POSTGRES: {}", err.getMessage())
                );
    }
}