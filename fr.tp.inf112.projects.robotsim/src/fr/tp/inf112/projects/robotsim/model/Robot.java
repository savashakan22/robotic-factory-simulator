package fr.tp.inf112.projects.robotsim.model;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

import com.fasterxml.jackson.annotation.JsonProperty;

import fr.tp.inf112.projects.canvas.model.Style;
import fr.tp.inf112.projects.canvas.model.impl.RGBColor;
import fr.tp.inf112.projects.robotsim.model.motion.Motion;
import fr.tp.inf112.projects.robotsim.model.path.FactoryPathFinder;
import fr.tp.inf112.projects.robotsim.model.shapes.CircularShape;
import fr.tp.inf112.projects.robotsim.model.shapes.PositionedShape;
import fr.tp.inf112.projects.robotsim.model.shapes.RectangularShape;

public class Robot extends Component {
	
	private static final long serialVersionUID = -1218857231970296747L;

	private static final Style STYLE = new ComponentStyle(RGBColor.GREEN, RGBColor.BLACK, 3.0f, null);

	private static final Style BLOCKED_STYLE = new ComponentStyle(RGBColor.RED, RGBColor.BLACK, 3.0f, new float[]{4.0f});

	private static final Style WAITING_STYLE = new ComponentStyle(RGBColor.ORANGE, RGBColor.BLACK, 3.0f, null);

	private static final int[][] NEIGHBOUR_OFFSETS = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

	private final Battery battery;
	
	private int speed;
	
	private List<Component> targetComponents;
	
	private transient Iterator<Component> targetComponentsIterator;
	
	private Component currTargetComponent;
	
	private transient Iterator<Position> currentPathPositionsIter;
	
	@JsonProperty("blocked")
	private transient volatile boolean blocked;

	private volatile Position blockedTargetPosition;
	
	private FactoryPathFinder pathFinder;

	private Robot() {
		this(null, null, null, null, null);
	}

	public Robot(final Factory factory,
				 final FactoryPathFinder pathFinder,
				 final CircularShape shape,
				 final Battery battery,
				 final String name ) {
		super(factory, shape, name);
		
		this.pathFinder = pathFinder;
		
		this.battery = battery;
		
		targetComponents = new ArrayList<>();
		currTargetComponent = null;
		currentPathPositionsIter = null;
		speed = 5;
		setBlocked(false);
		blockedTargetPosition = null;
	}

	@Override
	public String toString() {
		return super.toString() + " battery=" + battery + "]";
	}

	protected int getSpeed() {
		return speed;
	}

	protected void setSpeed(final int speed) {
		this.speed = speed;
	}
	
	public Position getBlockedTargetPosition() {
		return blockedTargetPosition;
	}
	
	private List<Component> getTargetComponents() {
		if (targetComponents == null) {
			targetComponents = new ArrayList<>();
		}
		
		return targetComponents;
	}
	
	public boolean addTargetComponent(final Component targetComponent) {
		return getTargetComponents().add(targetComponent);
	}
	
	public boolean removeTargetComponent(final Component targetComponent) {
		return getTargetComponents().remove(targetComponent);
	}
	
	@Override
	public boolean isMobile() {
		return true;
	}
	
	public boolean isBlocked() {
		return blocked;
	}

	public void setBlocked(boolean blocked) {
		if ( this.blocked != blocked) {
			this.blocked = blocked;
			notifyObservers();
		}
	}

	@Override
	public boolean behave() {
		if (getTargetComponents().isEmpty()) {
			return false;
		}
		
		if (currTargetComponent == null || hasReachedCurrentTarget()) {
			currTargetComponent = nextTargetComponentToVisit();
			computePathToCurrentTargetComponent();
		} else if (currentPathPositionsIter == null) {
			computePathToCurrentTargetComponent();
		}

		return moveToNextPathPosition() != 0;
	}
		
	private Component nextTargetComponentToVisit() {
		if (targetComponentsIterator == null || !targetComponentsIterator.hasNext()) {
			targetComponentsIterator = getTargetComponents().iterator();
		}
		
		return targetComponentsIterator.hasNext() ? targetComponentsIterator.next() : null;
	}
	
	private int moveToNextPathPosition() {
		final Position blockedBefore = blockedTargetPosition;
		final Position target = getTargetPosition();
		if (target == null) {
			setBlocked(true);
			return 0;
		}

		int displacement = moveIfFree(target);
		blockedTargetPosition = displacement == 0 ? target : null;

		if (displacement == 0 && isLivelyLocked()) {
			final Position freePosition = findFreeNeighbouringPosition();
			if (freePosition != null) {
				displacement = moveIfFree(freePosition);
				if (displacement != 0) {
					computePathToCurrentTargetComponent();
				}
			}
		}

		if (displacement != 0) {
			setBlocked(false);
		}
		if (displacement != 0 || !Objects.equals(blockedBefore, blockedTargetPosition)) {
			notifyObservers();
		}
		return displacement;
	}

	private void computePathToCurrentTargetComponent() {
		blockedTargetPosition = null;
		final List<Position> currentPathPositions = pathFinder.findPath(this, currTargetComponent);
		currentPathPositionsIter = currentPathPositions.iterator();
	}

	private int moveIfFree(final Position target) {
		final Factory factory = getFactory();
		final SynchronizedPosition cell = factory.getSynchronizedPosition(target);
		cell.lock();
		try {
			if (factory.getMobileComponentAt(target, this) != null) {
				return 0;
			}
			return new Motion(getPosition(), target).moveToTarget();
		} finally {
			cell.unlock();
		}
	}

	private Position getTargetPosition() {
		if (blockedTargetPosition != null) {
			return blockedTargetPosition;
		}
		return currentPathPositionsIter.hasNext() ? currentPathPositionsIter.next() : null;
	}

	public boolean isLivelyLocked() {
		final Component other = getFactory().getMobileComponentAt(blockedTargetPosition, this);
		return other instanceof Robot robot && getPosition().equals(robot.getBlockedTargetPosition());
	}

	private Position findFreeNeighbouringPosition() {
		final Factory factory = getFactory();
		final Position position = getPosition();
		final int step = factory.getPathResolution();

		for (final int[] offset : NEIGHBOUR_OFFSETS) {
			final int x = position.getxCoordinate() + offset[0] * step;
			final int y = position.getyCoordinate() + offset[1] * step;
			if (x < 0 || y < 0 || x + step > factory.getWidth() || y + step > factory.getHeight()) {
				continue;
			}

			final Position candidate = new Position(x, y);
			final PositionedShape cell = new RectangularShape(x, y, step, step);
			if (!factory.hasObstacleAt(cell) && factory.getMobileComponentAt(candidate, this) == null) {
				return candidate;
			}
		}

		return null;
	}

	private boolean hasReachedCurrentTarget() {
		return getPositionedShape().overlays(currTargetComponent.getPositionedShape());
	}
	
	@Override
	public boolean canBeOverlayed(final PositionedShape shape) {
		return true;
	}
	
	@Override
	public Style getStyle() {
		if (blockedTargetPosition != null) {
			return WAITING_STYLE;
		}
		return isBlocked() ? BLOCKED_STYLE : STYLE;
	}
}
