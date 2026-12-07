package reivajh06.kata5;

import reivajh06.kata5.domain.model.ComponentType;

import java.util.List;
import java.util.Map;

public record Evaluation(
		double totalPrice,
		Map<String, List<String>> componentsIncompatibilities,
		List<ComponentType> missingComponentTypes
) {
}
