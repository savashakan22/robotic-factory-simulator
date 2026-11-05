package fr.tp.inf112.projects.robotsim.model;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIdentityInfo;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.annotation.ObjectIdGenerators;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;

import fr.tp.inf112.projects.canvas.model.Point;
import fr.tp.inf112.projects.canvas.model.impl.BasicPoint;
import fr.tp.inf112.projects.robotsim.model.path.CustomDijkstraFactoryPathFinder;
import fr.tp.inf112.projects.robotsim.model.path.FactoryPathFinder;
import fr.tp.inf112.projects.robotsim.model.path.JGraphTDijkstraFactoryPathFinder;
import fr.tp.inf112.projects.robotsim.model.shapes.BasicPolygonShape;
import fr.tp.inf112.projects.robotsim.model.shapes.CircularShape;
import fr.tp.inf112.projects.robotsim.model.shapes.PositionedShape;
import fr.tp.inf112.projects.robotsim.model.shapes.RectangularShape;

public final class FactoryJson {

	private FactoryJson() {
	}

	public static ObjectMapper createMapper() {
		return new ObjectMapper()
				.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.NONE)
				.setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY)
				.addMixIn(Component.class, ComponentTypes.class)
				.addMixIn(PositionedShape.class, ShapeTypes.class)
				.addMixIn(FactoryPathFinder.class, PathFinderTypes.class)
				.addMixIn(Point.class, PointTypes.class);
	}

	@JsonIdentityInfo(generator = ObjectIdGenerators.IntSequenceGenerator.class, property = "ref")
	@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
	@JsonSubTypes({
			@JsonSubTypes.Type(value = Factory.class, name = "factory"),
			@JsonSubTypes.Type(value = Robot.class, name = "robot"),
			@JsonSubTypes.Type(value = Room.class, name = "room"),
			@JsonSubTypes.Type(value = Area.class, name = "area"),
			@JsonSubTypes.Type(value = Door.class, name = "door"),
			@JsonSubTypes.Type(value = Machine.class, name = "machine"),
			@JsonSubTypes.Type(value = Conveyor.class, name = "conveyor"),
			@JsonSubTypes.Type(value = ChargingStation.class, name = "chargingStation"),
			@JsonSubTypes.Type(value = Puck.class, name = "puck")
	})
	private interface ComponentTypes {
	}

	@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
	@JsonSubTypes({
			@JsonSubTypes.Type(value = RectangularShape.class, name = "rectangle"),
			@JsonSubTypes.Type(value = CircularShape.class, name = "circle"),
			@JsonSubTypes.Type(value = BasicPolygonShape.class, name = "polygon")
	})
	private interface ShapeTypes {
	}

	@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
	@JsonSubTypes({
			@JsonSubTypes.Type(value = JGraphTDijkstraFactoryPathFinder.class, name = "jgrapht"),
			@JsonSubTypes.Type(value = CustomDijkstraFactoryPathFinder.class, name = "custom")
	})
	private interface PathFinderTypes {
	}

	@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
	@JsonSubTypes(@JsonSubTypes.Type(value = BasicPoint.class, name = "point"))
	private interface PointTypes {
	}
}
