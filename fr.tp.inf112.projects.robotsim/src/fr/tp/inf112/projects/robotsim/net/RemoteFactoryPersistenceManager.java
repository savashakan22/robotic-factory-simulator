package fr.tp.inf112.projects.robotsim.net;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import fr.tp.inf112.projects.canvas.model.Canvas;
import fr.tp.inf112.projects.canvas.model.CanvasChooser;
import fr.tp.inf112.projects.canvas.model.impl.AbstractCanvasPersistenceManager;
import fr.tp.inf112.projects.robotsim.model.Factory;

public final class RemoteFactoryPersistenceManager extends AbstractCanvasPersistenceManager {

	private final InetSocketAddress server;

	public RemoteFactoryPersistenceManager(CanvasChooser chooser, InetSocketAddress server) {
		super(chooser);
		this.server = server;
	}

	@Override
	public Factory read(String canvasId) throws IOException {
		return (Factory) exchange(canvasId);
	}

	@Override
	public void persist(Canvas canvas) throws IOException {
		exchange(canvas);
	}

	public List<String> list() throws IOException {
		final List<?> names = (List<?>) exchange(PersistenceProtocol.Request.LIST);
		return names.stream().map(String.class::cast).toList();
	}

	@Override
	public boolean delete(Canvas canvas) {
		throw new UnsupportedOperationException("The persistence server supports save, open and list.");
	}

	private Object exchange(Object request) throws IOException {
		try (Socket socket = new Socket()) {
			socket.connect(server, 5_000);
			socket.setSoTimeout(5_000);
			final ObjectOutputStream output = new ObjectOutputStream(socket.getOutputStream());
			output.writeObject(request);
			output.flush();

			final ObjectInputStream input = new ObjectInputStream(socket.getInputStream());
			input.setObjectInputFilter(PersistenceProtocol.MODEL_FILTER);
			final PersistenceProtocol.Reply reply = (PersistenceProtocol.Reply) input.readObject();
			if (reply.error() != null) {
				throw new IOException(reply.error());
			}
			return reply.value();
		} catch (ClassNotFoundException exception) {
			throw new IOException("Unknown server response", exception);
		}
	}
}
