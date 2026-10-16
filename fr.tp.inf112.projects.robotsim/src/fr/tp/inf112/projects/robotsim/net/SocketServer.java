package fr.tp.inf112.projects.robotsim.net;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

final class SocketServer implements AutoCloseable {

	@FunctionalInterface
	interface Handler {
		void handle(Socket socket) throws IOException;
	}

	private static final Logger LOGGER = Logger.getLogger(SocketServer.class.getName());
	private final ServerSocket listener;
	private final ExecutorService workers;
	private final Handler handler;

	SocketServer(InetSocketAddress address, Handler handler) throws IOException {
		this.handler = handler;
		listener = new ServerSocket();
		try {
			listener.bind(address);
		} catch (IOException exception) {
			listener.close();
			throw exception;
		}
		workers = Executors.newFixedThreadPool(4);
	}

	int port() {
		return listener.getLocalPort();
	}

	void serve() throws IOException {
		while (!listener.isClosed()) {
			final Socket socket;
			try {
				socket = listener.accept();
			} catch (SocketException exception) {
				if (listener.isClosed()) {
					return;
				}
				throw exception;
			}
			workers.execute(() -> handle(socket));
		}
	}

	private void handle(Socket socket) {
		try (socket) {
			socket.setSoTimeout(5_000);
			handler.handle(socket);
		} catch (IOException exception) {
			LOGGER.log(Level.WARNING, "Socket request failed", exception);
		}
	}

	@Override
	public void close() throws IOException {
		try {
			listener.close();
		} finally {
			workers.shutdown();
		}
	}
}
