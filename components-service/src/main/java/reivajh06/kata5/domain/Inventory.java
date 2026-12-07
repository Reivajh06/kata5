package reivajh06.kata5.domain;

import reivajh06.kata5.domain.model.Component;

import java.util.*;

public class Inventory {

	private final List<Component> catalog;

	public Inventory() {
		this.catalog = new ArrayList<>();
	}

	public List<Component> catalog() {
		return new ArrayList<>(catalog);
	}

	public void addComponent(Component component) {
		if(!catalog.contains(component)) catalog.add(component);
	}

	public void addComponents(List<Component> components) {
		components.forEach(this::addComponent);
	}
}
