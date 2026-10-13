package fr.tp.inf112.projects.robotsim.model;

import java.util.concurrent.locks.ReentrantLock;

public final class SynchronizedPosition extends Position {

	private static final long serialVersionUID = 1L;

	private final ReentrantLock lock = new ReentrantLock();

	public SynchronizedPosition(int x, int y) {
		super(x, y);
	}

	public void lock() {
		lock.lock();
	}

	public void unlock() {
		lock.unlock();
	}
}
