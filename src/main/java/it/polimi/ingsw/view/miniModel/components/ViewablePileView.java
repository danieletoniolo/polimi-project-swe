package it.polimi.ingsw.view.miniModel.components;

import it.polimi.ingsw.view.miniModel.MiniModelObservable;
import it.polimi.ingsw.view.miniModel.MiniModelObserver;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a viewable pile in the mini model, observable by MiniModelObservers.
 * Manages a collection of ComponentView objects and notifies observers on changes.
 * Provides a JavaFX node and controller for GUI representation. It does not draw itself as text:
 * how many tiles fit on a row depends on the terminal, so the terminal interface lays it out.
 */
public class ViewablePileView implements MiniModelObservable {
    /** List of components that can be viewed in the pile. */
    private final List<ComponentView> viewableComponents;
    /** List of observers registered to this pile. */
    private final List<MiniModelObserver> observers;

    /**
     * Constructs an empty ViewablePileView.
     */
    public ViewablePileView() {
        this.viewableComponents = new ArrayList<>();
        this.observers = new ArrayList<>();
    }

    /**
     * Registers an observer to be notified of changes.
     * @param observer the observer to register
     */
    @Override
    public void registerObserver(MiniModelObserver observer) {
        synchronized (observers) {
            observers.add(observer);
        }
    }

    /**
     * Unregisters an observer so it will no longer receive notifications.
     * @param observer the observer to unregister
     */
    @Override
    public void unregisterObserver(MiniModelObserver observer) {
        synchronized (observers) {
            observers.remove(observer);
        }
    }

    /**
     * Notifies all registered observers of a change.
     */
    @Override
    public void notifyObservers() {
        synchronized (observers) {
            for (MiniModelObserver observer : observers) {
                observer.react();
            }
        }
    }

    /**
     * Adds a component to the pile and notifies observers of the change.
     * @param component the ComponentView to add
     */
    public void addComponent(ComponentView component) {
        viewableComponents.add(component);
        notifyObservers();
    }

    /**
     * Removes a component from the pile and notifies observers of the change.
     * @param component the ComponentView to remove
     */
    public void removeComponent(ComponentView component) {
        viewableComponents.remove(component);
        notifyObservers();
    }

    /**
     * Returns a copy of the list of viewable components in the pile.
     * @return an ArrayList containing the viewable components
     */
    public ArrayList<ComponentView> getViewableComponents() {
        return new ArrayList<>(viewableComponents);
    }

}

