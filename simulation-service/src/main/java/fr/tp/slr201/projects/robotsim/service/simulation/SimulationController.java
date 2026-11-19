package fr.tp.slr201.projects.robotsim.service.simulation;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

import jakarta.annotation.PreDestroy;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import fr.tp.inf112.projects.robotsim.model.Factory;
import fr.tp.inf112.projects.robotsim.net.RemoteFactoryPersistenceManager;

@RestController
@RequestMapping("/simulation")
class SimulationController {

	private static final Logger LOGGER = Logger.getLogger(SimulationController.class.getName());
	private final Map<String, Factory> running = new ConcurrentHashMap<>();
	private final RemoteFactoryPersistenceManager persistence;
	private final KafkaSimulationConfig.KafkaSimulationEvents events;

	SimulationController(@Value("${robotsim.persistence.host:127.0.0.1}") String host,
			@Value("${robotsim.persistence.port:9090}") int port,
			ObjectProvider<KafkaSimulationConfig.KafkaSimulationEvents> kafkaEvents) {
		persistence = new RemoteFactoryPersistenceManager(null, new InetSocketAddress(host, port));
		events = kafkaEvents.getIfAvailable();
	}

	@PostMapping("/{id}")
	boolean start(@PathVariable String id) {
		return running.computeIfAbsent(id, this::loadAndStart) != null;
	}

	private Factory loadAndStart(String id) {
		try {
			final Factory factory = persistence.read(id);
			if (events != null) {
				events.attachTo(factory);
			}
			factory.startSimulation();
			LOGGER.info(() -> "Started simulation of " + id);
			return factory;
		} catch (IOException exception) {
			LOGGER.log(Level.WARNING, "Could not load factory " + id, exception);
			return null;
		}
	}

	@GetMapping("/{id}")
	Factory read(@PathVariable String id) {
		final Factory factory = running.get(id);
		if (factory == null) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Factory is not being simulated");
		}
		return factory;
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	void stop(@PathVariable String id) {
		running.computeIfPresent(id, (key, factory) -> {
			factory.stopSimulation();
			LOGGER.info(() -> "Stopped simulation of " + key);
			return null;
		});
	}

	@PreDestroy
	void shutdown() {
		running.keySet().forEach(this::stop);
	}
}
