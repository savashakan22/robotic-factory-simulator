package fr.tp.inf112.projects.robotsim.net;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import com.fasterxml.jackson.databind.ObjectMapper;

import fr.tp.inf112.projects.robotsim.model.Factory;
import fr.tp.inf112.projects.robotsim.model.FactoryJson;

public final class SimulationClient {

	private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
	private final ObjectMapper json = FactoryJson.createMapper();
	private final URI baseUrl;

	public SimulationClient(URI baseUrl) {
		this.baseUrl = baseUrl;
	}

	public boolean start(String id) throws IOException, InterruptedException {
		return json.readValue(send(id, "POST"), Boolean.class);
	}

	public Factory read(String id) throws IOException, InterruptedException {
		return json.readValue(send(id, "GET"), Factory.class);
	}

	public void stop(String id) throws IOException, InterruptedException {
		send(id, "DELETE");
	}

	private String send(String id, String method) throws IOException, InterruptedException {
		final URI uri;
		try {
			final String prefix = baseUrl.getPath().replaceFirst("/$", "");
			uri = new URI(baseUrl.getScheme(), baseUrl.getAuthority(), prefix + "/simulation/" + id, null, null);
		} catch (URISyntaxException exception) {
			throw new IOException("Invalid simulation URI", exception);
		}
		final HttpRequest request = HttpRequest.newBuilder(uri)
				.timeout(Duration.ofSeconds(5))
				.method(method, HttpRequest.BodyPublishers.noBody())
				.build();
		final HttpResponse<String> reply = http.send(request, HttpResponse.BodyHandlers.ofString());
		if (reply.statusCode() < 200 || reply.statusCode() >= 300) {
			throw new IOException("Simulation request returned HTTP " + reply.statusCode() + " for " + id);
		}
		return reply.body();
	}
}
