package fr.tp.inf112.projects.robotsim.app;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.swing.SwingUtilities;

import fr.tp.inf112.projects.canvas.controller.CanvasViewerController;
import fr.tp.inf112.projects.canvas.controller.Observer;
import fr.tp.inf112.projects.canvas.model.Canvas;
import fr.tp.inf112.projects.canvas.model.CanvasPersistenceManager;
import fr.tp.inf112.projects.robotsim.model.Factory;

public class SimulatorController implements CanvasViewerController {

	private volatile Factory factoryModel;
	private final CanvasPersistenceManager persistenceManager;
	private final List<Observer> observers = new CopyOnWriteArrayList<>();
	private final Observer modelObserver = this::notifyViewer;

	public SimulatorController(CanvasPersistenceManager persistenceManager) {
		this(null, persistenceManager);
	}

	public SimulatorController(Factory factoryModel, CanvasPersistenceManager persistenceManager) {
		this.persistenceManager = persistenceManager;
		installCanvas(factoryModel);
	}

	@Override
	public boolean addObserver(Observer observer) {
		return observers.add(observer);
	}

	@Override
	public boolean removeObserver(Observer observer) {
		return observers.remove(observer);
	}

	@Override
	public void setCanvas(Canvas canvasModel) {
		stopAnimation();
		installCanvas((Factory) canvasModel);
	}

	protected final void installCanvas(Factory factory) {
		final Factory previous = factoryModel;
		if (previous != null) {
			previous.removeObserver(modelObserver);
		}
		factoryModel = factory;
		if (factory != null) {
			factory.addObserver(modelObserver);
		}
		notifyViewer();
	}

	protected final void notifyViewer() {
		if (observers.isEmpty()) {
			return;
		}
		if (SwingUtilities.isEventDispatchThread()) {
			observers.forEach(Observer::modelChanged);
		} else {
			SwingUtilities.invokeLater(this::notifyViewer);
		}
	}

	@Override
	public Factory getCanvas() {
		return factoryModel;
	}

	@Override
	public void startAnimation() {
		final Factory canvas = getCanvas();
		if (canvas != null) {
			canvas.startSimulation();
		}
	}

	@Override
	public void stopAnimation() {
		final Factory canvas = getCanvas();
		if (canvas != null) {
			canvas.stopSimulation();
		}
	}

	@Override
	public boolean isAnimationRunning() {
		final Factory canvas = getCanvas();
		return canvas != null && canvas.isSimulationStarted();
	}

	@Override
	public CanvasPersistenceManager getPersistenceManager() {
		return persistenceManager;
	}
}
