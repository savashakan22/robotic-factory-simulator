package fr.tp.inf112.projects.robotsim.net;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.logging.Logger;

public final class SocketHello {

	private static final Logger LOGGER = Logger.getLogger(SocketHello.class.getName());

	private SocketHello() {
	}

	public static void main(String[] args) throws Exception {
		if (args.length < 2) {
			throw new IllegalArgumentException("Usage: SocketHello server|client PORT [MESSAGE]");
		}
		final InetSocketAddress address = new InetSocketAddress("127.0.0.1", Integer.parseInt(args[1]));
		switch (args[0]) {
			case "server" -> {
				try (SocketServer server = new SocketServer(address, socket -> {
					final DataInputStream input = new DataInputStream(socket.getInputStream());
					final DataOutputStream output = new DataOutputStream(socket.getOutputStream());
					output.writeUTF("I received " + input.readUTF() + "!");
					output.flush();
				})) {
					LOGGER.info(() -> "Hello server listening on " + server.port());
					server.serve();
				}
			}
			case "client" -> {
				try (Socket socket = new Socket()) {
					socket.connect(address, 5_000);
					socket.setSoTimeout(5_000);
					final DataOutputStream output = new DataOutputStream(socket.getOutputStream());
					final DataInputStream input = new DataInputStream(socket.getInputStream());
					output.writeUTF(args.length < 3 ? "Hello World" : args[2]);
					output.flush();
					LOGGER.info(input.readUTF());
				}
			}
			default -> throw new IllegalArgumentException("Expected server or client");
		}
	}
}
