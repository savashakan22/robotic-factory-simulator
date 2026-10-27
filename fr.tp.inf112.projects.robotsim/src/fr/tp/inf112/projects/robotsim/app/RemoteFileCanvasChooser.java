package fr.tp.inf112.projects.robotsim.app;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Locale;

import javax.swing.JOptionPane;

import fr.tp.inf112.projects.canvas.view.FileCanvasChooser;
import fr.tp.inf112.projects.robotsim.net.RemoteFactoryPersistenceManager;

public final class RemoteFileCanvasChooser extends FileCanvasChooser {

	private final RemoteFactoryPersistenceManager models;

	public RemoteFileCanvasChooser(InetSocketAddress server) {
		super("factory", "Puck Factory");
		models = new RemoteFactoryPersistenceManager(null, server);
	}

	@Override
	protected String browseCanvases(boolean open) throws IOException {
		if (!open) {
			final String name = JOptionPane.showInputDialog(getViewer(), "Factory file name");
			return name == null || name.isBlank() ? null : name.trim();
		}
		final String[] names = models.list().toArray(String[]::new);
		if (names.length == 0) {
			JOptionPane.showMessageDialog(getViewer(), "The persistence server has no saved factories.");
			return null;
		}
		return (String) JOptionPane.showInputDialog(getViewer(), "Factory to open", "Open Canvas",
				JOptionPane.QUESTION_MESSAGE, null, names, names[0]);
	}

	@Override
	public String newCanvasId() throws IOException {
		final String name = browseCanvases(false);
		if (name == null || name.toLowerCase(Locale.ROOT).endsWith(".factory")) {
			return name;
		}
		return name + ".factory";
	}
}
