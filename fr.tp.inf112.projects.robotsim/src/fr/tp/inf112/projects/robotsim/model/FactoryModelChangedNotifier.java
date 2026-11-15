package fr.tp.inf112.projects.robotsim.model;

import fr.tp.inf112.projects.canvas.controller.Observable;

public interface FactoryModelChangedNotifier extends Observable {

	void notifyObservers();
}
