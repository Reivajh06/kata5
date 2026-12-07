package reivajh06.kata5.domain.model;

import java.util.List;

public record Component(
		String name,
		String brand,
		ComponentType type,
		double price,
		Dimension dimension,
		List<Component> incompatibleComponents
) {
}
