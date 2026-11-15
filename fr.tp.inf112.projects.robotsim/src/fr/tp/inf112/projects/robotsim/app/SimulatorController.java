package fr.tp.inf112.projects.robotsim.app;

import javax.swing.SwingUtilities;

import fr.tp.inf112.projects.canvas.controller.CanvasViewerController;
import fr.tp.inf112.projects.canvas.controller.Observer;
import fr.tp.inf112.projects.canvas.model.Canvas;
import fr.tp.inf112.projects.canvas.model.CanvasPersistenceManager;
import fr.tp.inf112.projects.robotsim.model.Factory;
import fr.tp.inf112.projects.robotsim.model.LocalFactoryModelChangedNotifier;

public class SimulatorController implements CanvasViewerController {

	private volatile Factory factoryModel;
	private final CanvasPersistenceManager persistenceManager;
	private final LocalFactoryModelChangedNotifier viewerNotifier = new LocalFactoryModelChangedNotifier();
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
		return viewerNotifier.addObserver(observer);
	}

	@Override
	public boolean removeObserver(Observer observer) {
		return viewerNotifier.removeObserver(observer);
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
		if (SwingUtilities.isEventDispatchThread()) {
			viewerNotifier.notifyObservers();
		} else {
			SwingUtilities.invokeLater(viewerNotifier::notifyObservers);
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
