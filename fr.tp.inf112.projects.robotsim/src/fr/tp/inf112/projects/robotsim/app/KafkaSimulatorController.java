package fr.tp.inf112.projects.robotsim.app;

import java.io.IOException;

import fr.tp.inf112.projects.canvas.model.CanvasPersistenceManager;
import fr.tp.inf112.projects.robotsim.net.FactorySimulationEventConsumer;
import fr.tp.inf112.projects.robotsim.net.SimulationClient;

public final class KafkaSimulatorController extends RemoteSimulatorController {

	private final String bootstrap;

	public KafkaSimulatorController(CanvasPersistenceManager persistence, SimulationClient simulation, String bootstrap) {
		super(persistence, simulation);
		this.bootstrap = bootstrap;
	}

	@Override
	protected void updateViewer(String id) throws IOException {
		new FactorySimulationEventConsumer(bootstrap, id).consume(this::isCurrentUpdater, this::acceptSnapshot);
	}
}
