package fr.tp.inf112.projects.robotsim.app;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

import fr.tp.inf112.projects.canvas.model.Canvas;
import fr.tp.inf112.projects.canvas.model.CanvasPersistenceManager;
import fr.tp.inf112.projects.robotsim.model.Factory;
import fr.tp.inf112.projects.robotsim.net.SimulationClient;

public class RemoteSimulatorController extends SimulatorController {

	private static final Logger LOGGER = Logger.getLogger(RemoteSimulatorController.class.getName());
	private final SimulationClient simulation;
	private volatile Thread updater;

	public RemoteSimulatorController(CanvasPersistenceManager persistence, SimulationClient simulation) {
		super(persistence);
		this.simulation = simulation;
	}

	@Override
	public synchronized void startAnimation() {
		final Factory canvas = getCanvas();
		if (canvas == null || canvas.getId() == null || isAnimationRunning()) {
			return;
		}
		final String id = canvas.getId();
		try {
			if (!simulation.start(id)) {
				throw new IllegalStateException("Could not start saved factory: " + id);
			}
			final Thread thread = new Thread(() -> runUpdates(id), "remote-simulation-updates");
			thread.setDaemon(true);
			updater = thread;
			thread.start();
			notifyViewer();
		} catch (IOException exception) {
			throw new IllegalStateException("Could not reach the simulation service", exception);
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
		}
	}

	@Override
	public synchronized void stopAnimation() {
		final Thread thread = updater;
		if (thread == null) {
			return;
		}

		final Factory canvas = getCanvas();
		try {
			simulation.stop(canvas.getId());
		} catch (IOException exception) {
			throw new IllegalStateException("Could not stop the remote simulation", exception);
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			return;
		}
		updater = null;
		thread.interrupt();
		canvas.stopSimulation();
		notifyViewer();
	}

	@Override
	public synchronized void setCanvas(Canvas canvas) {
		super.setCanvas(canvas);
	}

	@Override
	public boolean isAnimationRunning() {
		return updater != null;
	}

	private void runUpdates(String id) {
		try {
			updateViewer(id);
		} catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
		} catch (IOException | RuntimeException exception) {
			if (isCurrentUpdater()) {
				LOGGER.log(Level.WARNING, "Could not update factory " + id, exception);
			}
		} finally {
			synchronized (this) {
				if (isCurrentUpdater()) {
					updater = null;
					final Factory canvas = getCanvas();
					if (canvas != null) {
						canvas.stopSimulation();
					}
					notifyViewer();
				}
			}
		}
	}

	protected void updateViewer(String id) throws IOException, InterruptedException {
		while (isCurrentUpdater()) {
			acceptSnapshot(simulation.read(id));
			Thread.sleep(100);
		}
	}

	protected final boolean isCurrentUpdater() {
		return Thread.currentThread() == updater;
	}

	protected final synchronized void acceptSnapshot(Factory factory) {
		if (isCurrentUpdater() && getCanvas().getId().equals(factory.getId())) {
			installCanvas(factory);
			notifyViewer();
		}
	}
}
