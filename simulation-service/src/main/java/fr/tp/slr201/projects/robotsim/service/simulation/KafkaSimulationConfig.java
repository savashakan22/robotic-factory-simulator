package fr.tp.slr201.projects.robotsim.service.simulation;

import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.serializer.JsonSerializer;

import fr.tp.inf112.projects.robotsim.model.Factory;

@Configuration
@ConditionalOnProperty(name = "robotsim.kafka.enabled", havingValue = "true")
class KafkaSimulationConfig {

	@Bean
	KafkaAdmin kafkaAdmin(@Value("${robotsim.kafka.bootstrap:localhost:9092}") String bootstrap) {
		final KafkaAdmin admin = new KafkaAdmin(Map.of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap));
		admin.setOperationTimeout(4);
		return admin;
	}

	@Bean
	ProducerFactory<String, Factory> simulationProducer(
			@Value("${robotsim.kafka.bootstrap:localhost:9092}") String bootstrap, ObjectMapper mapper) {
		final JsonSerializer<Factory> serializer = new JsonSerializer<>(mapper);
		serializer.setAddTypeInfo(false);
		return new DefaultKafkaProducerFactory<>(Map.of(
				ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, bootstrap,
				ProducerConfig.ACKS_CONFIG, "all",
				ProducerConfig.MAX_BLOCK_MS_CONFIG, 3_000),
				new StringSerializer(), serializer);
	}

	@Bean
	KafkaTemplate<String, Factory> simulationEvents(ProducerFactory<String, Factory> producer) {
		return new KafkaTemplate<>(producer);
	}

	@Bean
	KafkaSimulationEvents kafkaSimulationEvents(KafkaTemplate<String, Factory> events, KafkaAdmin admin) {
		return new KafkaSimulationEvents(events, admin);
	}

	record KafkaSimulationEvents(KafkaTemplate<String, Factory> events, KafkaAdmin admin) {

		void attachTo(Factory factory) {
			factory.setNotifier(new KafkaFactoryModelChangeNotifier(factory, events, admin));
		}
	}
}
