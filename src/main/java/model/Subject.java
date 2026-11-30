package model;

import java.util.ArrayList;
import java.util.List;

/**
 * Partecipante Subject del Design Pattern GoF Observer (Lezioni 33-34).
 * Conosce la lista astratta degli Observer registrati (accoppiamento minimale)
 * e inoltra in broadcast la notifica a ogni cambio di stato.
 */
public abstract class Subject {

    private final List<Observer> observers = new ArrayList<>();

    public void attach(Observer observer) {
        if (observer != null && !observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void detach(Observer observer) {
        observers.remove(observer);
    }

    protected void notifyObservers() {
        for (Observer observer : new ArrayList<>(observers)) {
            observer.update();
        }
    }
}
