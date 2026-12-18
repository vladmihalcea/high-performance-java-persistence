package com.hpjp.playground;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Conteneur PostgreSQL partagé par les tests qui l'importent.
 * {@code @ServiceConnection} branche automatiquement la DataSource dessus
 * (URL, user, mot de passe) : pas besoin de propriétés spring.datasource.*.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        // Même version que le docker-compose.yml
        return new PostgreSQLContainer("postgres:19");
    }
}
