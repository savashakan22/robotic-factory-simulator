package fr.tp.slr201.projects.robotsim.service.simulation;

import java.util.logging.Level;
import java.util.logging.Logger;

import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;

import fr.tp.inf112.projects.canvas.controller.Observer;
import fr.tp.inf112.projects.robotsim.model.Factory;
import fr.tp.inf112.projects.robotsim.model.FactoryModelChangedNotifier;
import fr.tp.inf112.projects.robotsim.net.SimulationTopics;

final class KafkaFactoryModelChangeNotifier implements FactoryModelChangedNotifier {

	private static final Logger LOGGER = Logger.getLogger(KafkaFactoryModelChangeNotifier.class.getName());
	private final Factory factory;
	private final KafkaTemplate<String, Factory> events;
	private final String topic;

	KafkaFactoryModelChangeNotifier(Factory factory, KafkaTemplate<String, Factory> events, KafkaAdmin admin) {
		this.factory = factory;
		this.events = events;
		topic = SimulationTopics.forFactory(factory.getId());
		admin.createOrModifyTopics(TopicBuilder.name(topic).partitions(1).replicas(1).build());
	}

	@Override
	public synchronized void notifyObservers() {
		try {
			events.send(topic, factory.getId(), factory).whenComplete((result, failure) -> {
				if (failure != null) {
					LOGGER.log(Level.WARNING, "Could not publish snapshot on " + topic, failure);
				}
			});
		} catch (RuntimeException exception) {
			LOGGER.log(Level.WARNING, "Could not publish snapshot on " + topic, exception);
		}
	}

	@Override
	public boolean addObserver(Observer observer) {
		return false;
	}

	@Override
	public boolean removeObserver(Observer observer) {
		return false;
	}
}
