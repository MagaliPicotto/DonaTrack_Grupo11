package com.donatrack.incentivos;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
@ConfigurationPropertiesScan(basePackageClasses = com.donatrack.incentivos.config.AutenticacionProperties.class)
public class ServicioIncentivosApplication {

	public static void main(String[] args) {
		SpringApplication.run(ServicioIncentivosApplication.class, args);
	}

}
