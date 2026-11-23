package fr.tp.inf112.projects.robotsim.net;

import java.io.IOException;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRebalanceListener;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.InterruptException;
import org.apache.kafka.common.serialization.StringDeserializer;

import fr.tp.inf112.projects.robotsim.model.Factory;
import fr.tp.inf112.projects.robotsim.model.FactoryJson;

public final class FactorySimulationEventConsumer {

	private final String bootstrap;
	private final String factoryId;

	public FactorySimulationEventConsumer(String bootstrap, String factoryId) {
		this.bootstrap = bootstrap;
		this.factoryId = factoryId;
	}

	public void consume(BooleanSupplier active, Consumer<Factory> update) throws IOException {
		final var mapper = FactoryJson.createMapper();
		final var consumer = new KafkaConsumer<String, String>(settings(), new StringDeserializer(), new StringDeserializer());
		try {
			consumer.subscribe(List.of(SimulationTopics.forFactory(factoryId)), latestSnapshot(consumer));
			while (active.getAsBoolean()) {
				for (final var record : consumer.poll(Duration.ofMillis(100))) {
					if (!active.getAsBoolean()) {
						return;
					}
					update.accept(mapper.readValue(record.value(), Factory.class));
				}
			}
		} catch (InterruptException exception) {
			Thread.currentThread().interrupt();
		} finally {
			final boolean interrupted = Thread.interrupted();
			try {
				consumer.close(Duration.ofSeconds(2));
			} finally {
				if (interrupted) {
					Thread.currentThread().interrupt();
				}
			}
		}
	}

	private Properties settings() {
		final Properties properties = new Properties();
		properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap);
		properties.put(ConsumerConfig.GROUP_ID_CONFIG, "factory-viewer-" + UUID.randomUUID());
		properties.put(ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);
		properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "latest");
		return properties;
	}

	private ConsumerRebalanceListener latestSnapshot(KafkaConsumer<String, String> consumer) {
		return new ConsumerRebalanceListener() {
			@Override
			public void onPartitionsRevoked(Collection<TopicPartition> partitions) {
			}

			@Override
			public void onPartitionsAssigned(Collection<TopicPartition> partitions) {
				if (partitions.isEmpty()) {
					return;
				}
				// Start at the most recent snapshot so a stationary factory also appears.
				final var first = consumer.beginningOffsets(partitions, Duration.ofSeconds(3));
				final var end = consumer.endOffsets(partitions, Duration.ofSeconds(3));
				for (final TopicPartition partition : partitions) {
					consumer.seek(partition, Math.max(first.get(partition), end.get(partition) - 1));
				}
			}
		};
	}
}
