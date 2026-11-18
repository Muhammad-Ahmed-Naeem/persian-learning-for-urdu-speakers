package com.persianlearning.patterns.observer;

import java.util.ArrayList;
import java.util.List;

/**
 * Abstract base class for subjects in the Observer pattern.
 * It owns the observer registry and the notification loop.
 */
public abstract class Observable {

    /** The registered observers. */
    private final List<Observer> observers = new ArrayList<>();

    /** Set to true while a notification is in progress. */
    private boolean notifying = false;

    /** Observers removed during a notification are collected here. */
    private final List<Observer> pendingRemovals = new ArrayList<>();

    /** Registers an observer. Duplicate registrations are ignored. */
    public void addObserver(Observer observer) {
        if (observer == null) {
            throw new NullPointerException("observer");
        }
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    /** Unregisters an observer. Does nothing if the observer is absent. */
    public void removeObserver(Observer observer) {
        if (!notifying) {
            observers.remove(observer);
        } else {
            pendingRemovals.add(observer);
        }
    }

    /** @return the number of currently registered observers */
    public int countObservers() {
        return observers.size();
    }

    /** Removes all observers. */
    public void clearObservers() {
        observers.clear();
    }

    /**
     * Notifies every registered observer. Subclasses call this after
     * mutating their state.
     */
    protected void notifyObservers() {
        notifying = true;
        try {
            // Iterate over a snapshot so observers can add/remove safely.
            List<Observer> snapshot = new ArrayList<>(observers);
            for (Observer observer : snapshot) {
                dispatch(observer);
            }
        } finally {
            notifying = false;
            if (!pendingRemovals.isEmpty()) {
                observers.removeAll(pendingRemovals);
                pendingRemovals.clear();
            }
        }
    }

    /**
     * Dispatches the notification to a single observer. Subclasses
     * implement this to call update with the appropriate argument.
     *
     * @param observer the observer to notify
     */
    protected abstract void dispatch(Observer observer);
}
