package reivajh06.kata5.domain;

import reivajh06.kata5.domain.model.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class Inventory {

	private final Map<UUID, Component> catalog;

	public Inventory() {
		this.catalog = new HashMap<>();
	}

	public Map<UUID, Component> catalog() {
		return new HashMap<>(catalog);
	}

	public void addComponent(Component component) {
		catalog.putIfAbsent(UUID.randomUUID(), component);
	}

	public void addComponents(List<Component> components) {
		components.forEach(this::addComponent);
	}
}
