package fr.tp.slr201.projects.robotsim.service.simulation;

import java.util.logging.Logger;

import org.springframework.web.client.RestClient;

public final class HelloClient {

	private static final Logger LOGGER = Logger.getLogger(HelloClient.class.getName());

	private HelloClient() {
	}

	public static void main(String[] args) {
		final String baseUrl = args.length == 0 ? "http://127.0.0.1:8080" : args[0];
		final HelloController.Greeting greeting = RestClient.create(baseUrl).get()
				.uri("/hello?name={name}", "Robot")
				.retrieve().body(HelloController.Greeting.class);
		if (greeting != null) {
			LOGGER.info(greeting.message());
		}
	}
}
