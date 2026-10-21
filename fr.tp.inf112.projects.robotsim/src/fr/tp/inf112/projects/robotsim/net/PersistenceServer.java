package fr.tp.inf112.projects.robotsim.net;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import fr.tp.inf112.projects.robotsim.model.Factory;
import fr.tp.inf112.projects.robotsim.model.FactoryPersistenceManager;

public final class PersistenceServer implements AutoCloseable {

	private static final Logger LOGGER = Logger.getLogger(PersistenceServer.class.getName());
	private final FactoryPersistenceManager persistence = new FactoryPersistenceManager(null);
	private final SocketServer server;
	private final Path folder;

	public PersistenceServer(InetSocketAddress address, Path folder) throws IOException {
		this.folder = Files.createDirectories(folder).toRealPath();
		server = new SocketServer(address, this::handle);
	}

	public int port() {
		return server.port();
	}

	public void serve() throws IOException {
		server.serve();
	}

	private void handle(Socket socket) throws IOException {
		final ObjectInputStream input = new ObjectInputStream(socket.getInputStream());
		input.setObjectInputFilter(PersistenceProtocol.MODEL_FILTER);
		PersistenceProtocol.Reply reply;
		try {
			reply = new PersistenceProtocol.Reply(process(input.readObject()), null);
		} catch (ClassNotFoundException | IOException | IllegalArgumentException exception) {
			LOGGER.log(Level.WARNING, "Persistence request failed", exception);
			reply = new PersistenceProtocol.Reply(null, exception.toString());
		}
		final ObjectOutputStream output = new ObjectOutputStream(socket.getOutputStream());
		output.writeObject(reply);
		output.flush();
	}

	private Object process(Object request) throws IOException {
		if (request == PersistenceProtocol.Request.LIST) {
			try (var files = Files.list(folder)) {
				return files.filter(path -> Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS))
						.map(path -> path.getFileName().toString())
						.filter(name -> name.toLowerCase(Locale.ROOT).endsWith(".factory"))
						.sorted()
						.collect(Collectors.toCollection(ArrayList::new));
			}
		}

		if (request instanceof String id) {
			final Path file = resolve(id);
			if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
				throw new IOException("Unknown factory: " + id);
			}
			final Factory factory = (Factory) persistence.read(file.toString());
			factory.setId(file.getFileName().toString());
			return factory;
		}

		if (request instanceof Factory factory) {
			final Path file = resolve(factory.getId());
			final Path temporary = Files.createTempFile(folder, "factory-", ".tmp");
			try {
				persistence.persist(factory, temporary);
				try {
					Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
				} catch (AtomicMoveNotSupportedException exception) {
					Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
				}
			} finally {
				Files.deleteIfExists(temporary);
			}
			return Boolean.TRUE;
		}

		throw new IllegalArgumentException("Unrecognized persistence request");
	}

	private Path resolve(String id) {
		if (id == null || !id.matches("[\\p{L}\\p{N}][\\p{L}\\p{N} _.-]{0,199}")
				|| !id.toLowerCase(Locale.ROOT).endsWith(".factory")) {
			throw new IllegalArgumentException("Expected a .factory file name");
		}
		return folder.resolve(id);
	}

	@Override
	public void close() throws IOException {
		server.close();
	}

	public static void main(String[] args) throws IOException {
		final Path folder = Path.of(args.length == 0 ? "data" : args[0]);
		try (PersistenceServer server = new PersistenceServer(PersistenceProtocol.address(), folder)) {
			LOGGER.info(() -> "Factory persistence listening on " + server.port() + ", data: " + server.folder);
			server.serve();
		}
	}
}
