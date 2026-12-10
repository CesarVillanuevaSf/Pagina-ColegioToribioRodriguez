package com.utp.Proyecto_ColegioToribio.config;

import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.utp.Proyecto_ColegioToribio.service.DatosDemoService;

@Configuration
@Profile("demo & !prod & !migrar & !aprovisionar")
public class DemoEscolar {
    @Bean
    ApplicationRunner cargarDemo(DatosDemoService datos) {
        return args -> datos.preparar();
    }
}
