package fr.tp.inf112.projects.robotsim.model;

import java.util.concurrent.CopyOnWriteArrayList;

import fr.tp.inf112.projects.canvas.controller.Observer;

public final class LocalFactoryModelChangedNotifier implements FactoryModelChangedNotifier {

	private final CopyOnWriteArrayList<Observer> observers = new CopyOnWriteArrayList<>();

	@Override
	public boolean addObserver(Observer observer) {
		return observers.addIfAbsent(observer);
	}

	@Override
	public boolean removeObserver(Observer observer) {
		return observers.remove(observer);
	}

	@Override
	public void notifyObservers() {
		observers.forEach(Observer::modelChanged);
	}
}
