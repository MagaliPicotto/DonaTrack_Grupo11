package com.donaciones.serviciodonacionesydonantes;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ServicioDonacionesYDonantesApplication {

	public static void main(String[] args) {
		SpringApplication.run(ServicioDonacionesYDonantesApplication.class, args);
	}

}
