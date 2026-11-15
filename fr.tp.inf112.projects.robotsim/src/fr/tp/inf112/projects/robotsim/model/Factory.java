package fr.tp.inf112.projects.robotsim.model;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import com.fasterxml.jackson.annotation.JsonProperty;

import fr.tp.inf112.projects.canvas.controller.Observable;
import fr.tp.inf112.projects.canvas.controller.Observer;
import fr.tp.inf112.projects.canvas.model.Canvas;
import fr.tp.inf112.projects.canvas.model.Figure;
import fr.tp.inf112.projects.canvas.model.Style;
import fr.tp.inf112.projects.robotsim.model.shapes.PositionedShape;
import fr.tp.inf112.projects.robotsim.model.shapes.RectangularShape;

public class Factory extends Component implements Canvas, Observable {

	private static final long serialVersionUID = 5156526483612458192L;
	
	private static final ComponentStyle DEFAULT = new ComponentStyle(5.0f);

    private final List<Component> components;

	private transient volatile FactoryModelChangedNotifier notifier;

	@JsonProperty("simulationStarted")
	private transient volatile boolean simulationStarted;
	private transient List<Thread> componentThreads;
	private transient ConcurrentMap<Long, SynchronizedPosition> positions;
	
	private int pathResolution;

	private Factory() {
		this(0, 0, null, 5);
	}

	public Factory(final int width,
				   final int height,
				   final String name,
				   final int pathResolution) {
		super(null, new RectangularShape(0, 0, width, height), name);
		
		this.pathResolution = pathResolution;
		components = new ArrayList<>();
		initializeRuntime();
	}

	private void readObject(ObjectInputStream stream) throws IOException, ClassNotFoundException {
		stream.defaultReadObject();
		initializeRuntime();
	}

	private void initializeRuntime() {
		notifier = new LocalFactoryModelChangedNotifier();
		positions = new ConcurrentHashMap<>();
		componentThreads = new ArrayList<>();
	}

	public void setNotifier(FactoryModelChangedNotifier notifier) {
		this.notifier = Objects.requireNonNull(notifier);
	}

	@Override
	public boolean addObserver(Observer observer) {
		return notifier.addObserver(observer);
	}

	@Override
	public boolean removeObserver(Observer observer) {
		return notifier.removeObserver(observer);
	}

	protected void notifyObservers() {
		notifier.notifyObservers();
	}
	
	public boolean addComponent(final Component component) {
		if (components.add(component)) {
			notifyObservers();
			
			return true;
		}
		
		return false;
	}

	public boolean removeComponent(final Component component) {
		if (components.remove(component)) {
			notifyObservers();
			
			return true;
		}
		
		return false;
	}

	protected List<Component> getComponents() {
		return components;
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Override
	public Collection<Figure> getFigures() {
		return (Collection) components;
	}
	
	public int getPathResolution() {
		return pathResolution;
	}

	public void setPathResolution(int pathResolution) {
		this.pathResolution = pathResolution;
	}

	@Override
	public String toString() {
		return super.toString() + " components=" + components + "]";
	}
	
	public boolean isSimulationStarted() {
		return simulationStarted;
	}

	public void startSimulation() {
		synchronized (this) {
			if (simulationStarted) {
				return;
			}
			simulationStarted = true;
			behave();
		}
		notifyObservers();
	}

	public void stopSimulation() {
		final List<Thread> stoppedThreads;
		synchronized (this) {
			if (!simulationStarted) {
				return;
			}
			simulationStarted = false;
			stoppedThreads = new ArrayList<>(componentThreads);
			componentThreads.clear();
			stoppedThreads.forEach(Thread::interrupt);
		}

		if (!stoppedThreads.contains(Thread.currentThread())) {
			for (final Thread thread : stoppedThreads) {
				try {
					thread.join();
				} catch (InterruptedException exception) {
					Thread.currentThread().interrupt();
					break;
				}
			}
		}
		notifyObservers();
	}

	@Override
	public synchronized boolean behave() {
		if (!simulationStarted || !componentThreads.isEmpty()) {
			return false;
		}
		for (final Component component : getComponents()) {
			final Thread worker = new Thread(component, "simulation-" + component.getName());
			worker.setDaemon(true);
			componentThreads.add(worker);
			worker.start();
		}
		return !componentThreads.isEmpty();
	}

	public SynchronizedPosition getSynchronizedPosition(final Position position) {
		final int x = Math.floorDiv(position.getxCoordinate(), pathResolution);
		final int y = Math.floorDiv(position.getyCoordinate(), pathResolution);
		final long key = ((long) x << 32) | (y & 0xffffffffL);
		return positions.computeIfAbsent(key, ignored -> new SynchronizedPosition(x * pathResolution, y * pathResolution));
	}
	
	@Override
	public Style getStyle() {
		return DEFAULT;
	}
	
	public boolean hasObstacleAt(final PositionedShape shape) {
		for (final Component component : getComponents()) {
			if (component.overlays(shape) && !component.canBeOverlayed(shape)) {
				return true;
			}
		}
		
		return false;
	}
	
	public boolean hasMobileComponentAt(final PositionedShape shape,
										final Component movingComponent) {
		for (final Component component : getComponents()) {
			if (component != movingComponent && component.isMobile() && component.overlays(shape)) {
				return true;
			}
		}
		
		return false;
	}
	
	public Component getMobileComponentAt(	final Position position,
											final Component ignoredComponent) {
		if (position == null) {
			return null;
		}
		
		return getMobileComponentAt(new RectangularShape(position.getxCoordinate(), position.getyCoordinate(), 2, 2), ignoredComponent);
	}
	
	public Component getMobileComponentAt(	final PositionedShape shape,
											final Component ignoredComponent) {
		if (shape == null) {
			return null;
		}
		
		for (final Component component : getComponents()) {
			if (component != ignoredComponent && component.isMobile() && component.overlays(shape)) {
				return component;
			}
		}
		
		return null;
	}
}
