package reivajh06.kata5.endpoints;

import io.javalin.http.Context;
import io.javalin.http.Handler;
import io.javalin.http.HttpStatus;
import org.jetbrains.annotations.NotNull;
import reivajh06.kata5.Evaluation;
import reivajh06.kata5.JsonHandler;
import reivajh06.kata5.domain.model.Component;
import reivajh06.kata5.domain.model.ComponentType;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class PostEvaluate implements Handler {

	@Override
	public void handle(@NotNull Context ctx) throws Exception {
		List<Component> build;

		try {
			build = Arrays.stream(JsonHandler.deserialize(ctx.body(), Component[].class)).toList();

		} catch(Exception e) {
			ctx.status(HttpStatus.BAD_REQUEST).result(JsonHandler.serialize(Map.of(
					"error", "Build components are malformed or not correctly defined"
			)));
			return;
		}

		ctx.result(jsonEvaluation(build));
	}

	private String jsonEvaluation(List<Component> build) {
		List<ComponentType> buildTypes = build.stream().map(Component::type).toList();

		return JsonHandler.serialize(new Evaluation(
				build.stream()
						.mapToDouble(Component::price)
						.sum(),
				build.stream()
						.collect(Collectors.toMap(Component::name, Component::incompatibleComponents)),
				Arrays.stream(ComponentType.values())
						.filter(t -> !buildTypes.contains(t))
						.toList()
		));
	}
}
