package fr.tp.inf112.projects.robotsim.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import fr.tp.inf112.projects.canvas.model.impl.RGBColor;
import fr.tp.inf112.projects.robotsim.app.SimulatorApplication;
import fr.tp.inf112.projects.robotsim.model.path.JGraphTDijkstraFactoryPathFinder;
import fr.tp.inf112.projects.robotsim.model.shapes.CircularShape;
import fr.tp.inf112.projects.robotsim.model.shapes.RectangularShape;

class FactoryJsonTest {

	@Test
	void roundTripPreservesGeometryReferencesAndRobotStatus() throws Exception {
		final var original = SimulatorApplication.createDemoFactory();
		original.setId("demo.factory");
		robot(original).setBlocked(true);
		final var mapper = FactoryJson.createMapper();
		final String json = mapper.writeValueAsString(original);
		final var restored = mapper.readValue(json, Factory.class);

		assertEquals(original.getId(), restored.getId());
		assertEquals(original.getWidth(), restored.getWidth());
		assertEquals(original.getFigures().size(), restored.getFigures().size());
		final Room room = restored.getFigures().stream().filter(Room.class::isInstance)
				.map(Room.class::cast).findFirst().orElseThrow();
		assertSame(restored, room.getFactory());
		assertTrue(restored.getFigures().stream().anyMatch(figure -> figure == room.getDoors().get(0)));
		assertTrue(robot(restored).isBlocked());
		assertFalse(restored.isSimulationStarted());
		assertFalse(json.contains("componentThreads"));
	}

	@Test
	void restoredFactoryCanSimulateAndReportThatItIsRunning() throws Exception {
		final var mapper = FactoryJson.createMapper();
		final var original = SimulatorApplication.createDemoFactory();
		final var restored = mapper.readValue(mapper.writeValueAsString(original), Factory.class);
		final var robot = robot(restored);
		final var start = new Position(robot.getxCoordinate(), robot.getyCoordinate());

		restored.startSimulation();
		try {
			final long deadline = System.nanoTime() + Duration.ofSeconds(5).toNanos();
			while (start.equals(robot.getPosition()) && System.nanoTime() < deadline) {
				Thread.sleep(20);
			}
			assertNotEquals(start, robot.getPosition());
			assertTrue(mapper.readValue(mapper.writeValueAsString(restored), Factory.class).isSimulationStarted());
		} finally {
			restored.stopSimulation();
		}
	}

	@Test
	void roundTripPreservesTemporaryBlockingColor() throws Exception {
		final var factory = new Factory(30, 10, "Waiting robots", 5);
		final var pathFinder = new JGraphTDijkstraFactoryPathFinder(factory, 5);
		final var waitingRobot = new Robot(factory, pathFinder, new CircularShape(0, 0, 2), new Battery(10), "Waiting");
		new Robot(factory, pathFinder, new CircularShape(5, 0, 2), new Battery(10), "Obstacle");
		waitingRobot.addTargetComponent(new ChargingStation(factory, new RectangularShape(10, 0, 5, 5), "Goal"));

		assertFalse(waitingRobot.behave());
		assertSame(RGBColor.ORANGE, waitingRobot.getStyle().getBackgroundColor());
		final var mapper = FactoryJson.createMapper();
		final var restored = mapper.readValue(mapper.writeValueAsString(factory), Factory.class);
		assertSame(RGBColor.ORANGE, robot(restored).getStyle().getBackgroundColor());
	}

	private Robot robot(Factory factory) {
		return factory.getFigures().stream().filter(Robot.class::isInstance)
				.map(Robot.class::cast).findFirst().orElseThrow();
	}
}
