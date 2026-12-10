package com.utp.Proyecto_ColegioToribio.config;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationVersion;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnNotWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
public class MigracionesEscolares {
    @Bean
    @Profile("migrar")
    @ConditionalOnNotWebApplication
    ApplicationRunner migrar(DataSource datos) {
        return args -> flyway(datos).migrate();
    }

    @Bean
    @Profile("prod")
    ApplicationRunner validarMigraciones(DataSource datos) {
        return args -> {
            Flyway flyway = flyway(datos);
            flyway.validate();
            if (flyway.info().pending().length > 0 || flyway.info().current() == null) {
                throw new IllegalStateException("Aplica las migraciones del colegio antes de iniciar el servidor.");
            }
        };
    }

    private Flyway flyway(DataSource datos) {
        return Flyway.configure().dataSource(datos).baselineVersion(MigrationVersion.fromVersion("0"))
                .baselineOnMigrate(true).cleanDisabled(true).load();
    }
}
