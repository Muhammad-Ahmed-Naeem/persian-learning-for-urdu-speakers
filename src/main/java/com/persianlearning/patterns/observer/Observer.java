package com.persianlearning.patterns.observer;

/**
 * The contract that every observer must fulfill.
 * A subject notifies observers by calling update.
 */
public interface Observer {
    /**
     * Called by the subject whenever its state changes.
     *
     * @param subject the subject that changed, so the observer can query the fields it needs
     */
    void update(Observable subject);
}
