package es.jualas.oposicionesjava;

import org.springframework.boot.SpringApplication;

public class TestOposicionesJavaApplication {

	public static void main(String[] args) {
		SpringApplication.from(OposicionesJavaApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
