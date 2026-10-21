package fr.tp.inf112.projects.robotsim.net;

import java.io.ObjectInputFilter;
import java.io.Serializable;
import java.net.InetSocketAddress;

public final class PersistenceProtocol {

	private static final int DEFAULT_PORT = 9090;
	static final ObjectInputFilter MODEL_FILTER = ObjectInputFilter.Config.createFilter(
			"maxdepth=80;maxrefs=100000;maxbytes=8388608;maxarray=100000;"
			+ "java.lang.String;java.lang.Object;java.lang.Enum;java.lang.Boolean;java.util.*;"
			+ "fr.tp.inf112.projects.robotsim.**;fr.tp.inf112.projects.canvas.model.**;!*");

	enum Request {
		LIST
	}

	record Reply(Object value, String error) implements Serializable {
	}

	private PersistenceProtocol() {
	}

	public static InetSocketAddress address() {
		return new InetSocketAddress(System.getProperty("robotsim.persistence.host", "127.0.0.1"),
				Integer.getInteger("robotsim.persistence.port", DEFAULT_PORT));
	}
}
