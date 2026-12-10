package com.utp.Proyecto_ColegioToribio;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class Application {

	public static void main(String[] args) {
		var contexto = SpringApplication.run(Application.class, args);
		if (contexto.getEnvironment().matchesProfiles("migrar", "aprovisionar")) {
			contexto.close();
		}
	}

}
