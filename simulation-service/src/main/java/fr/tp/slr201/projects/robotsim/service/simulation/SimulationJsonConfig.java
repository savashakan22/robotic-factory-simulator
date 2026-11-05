package fr.tp.slr201.projects.robotsim.service.simulation;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import fr.tp.inf112.projects.robotsim.model.FactoryJson;

@Configuration
class SimulationJsonConfig {

	@Bean
	ObjectMapper objectMapper() {
		return FactoryJson.createMapper();
	}
}
