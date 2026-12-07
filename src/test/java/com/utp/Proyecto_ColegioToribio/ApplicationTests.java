package com.utp.Proyecto_ColegioToribio;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:colegio-test",
		"spring.datasource.username=sa",
		"spring.datasource.password="
})
class ApplicationTests {

	@Test
	void contextLoads() {
	}

}
