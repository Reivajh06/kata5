package reivajh06.kata5.adapters.javalin.endpoints;

import io.javalin.http.Context;
import io.javalin.http.Handler;
import org.jetbrains.annotations.NotNull;
import reivajh06.kata5.JsonHandler;
import reivajh06.kata5.domain.model.Component;

import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public class GetCatalog implements Handler {

	private final Supplier<Map<UUID, Component>> catalogSupplier;

	public GetCatalog(Supplier<Map<UUID, Component>> catalogSupplier) {
		this.catalogSupplier = catalogSupplier;
	}

	@Override
	public void handle(@NotNull Context ctx) throws Exception {
		ctx.result(JsonHandler.serialize(catalogSupplier.get()));
	}
}
