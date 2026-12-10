package reivajh06.kata5;

import org.junit.jupiter.api.Test;
import reivajh06.kata5.domain.model.Component;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class SampleInventoryTest {

	@Test
	void every_replica_builds_the_same_catalog() {
		// Each replica calls create() on startup: the kata requires the same query to give the same result on all of them
		assertEquals(SampleInventory.create().catalog(), SampleInventory.create().catalog());
	}

	@Test
	void component_names_are_unique() {
		List<Component> catalog = SampleInventory.create().catalog();
		Set<String> names = catalog.stream().map(Component::name).collect(Collectors.toSet());

		assertEquals(catalog.size(), names.size(), "names are used as ids, so they must be unique");
	}

	@Test
	void every_incompatibility_points_to_a_component_in_the_catalog() {
		List<Component> catalog = SampleInventory.create().catalog();
		Set<String> names = catalog.stream().map(Component::name).collect(Collectors.toSet());

		for (Component component : catalog)
			for (String incompatible : component.incompatibleComponents())
				assertTrue(names.contains(incompatible), component.name() + " lists unknown component " + incompatible);
	}
}
