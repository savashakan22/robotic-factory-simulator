package fr.tp.inf112.projects.robotsim.net;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class SimulationTopics {

	private SimulationTopics() {
	}

	public static String forFactory(String id) {
		if (id.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,199}")) {
			return "simulation-" + id;
		}
		try {
			final byte[] digest = MessageDigest.getInstance("SHA-256")
					.digest(id.getBytes(StandardCharsets.UTF_8));
			return "simulation-_" + HexFormat.of().formatHex(digest);
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 unavailable", exception);
		}
	}
}
