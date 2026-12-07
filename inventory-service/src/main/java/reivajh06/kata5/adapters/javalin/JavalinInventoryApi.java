package reivajh06.kata5.adapters.javalin;

import io.javalin.Javalin;
import io.javalin.config.JavalinConfig;
import reivajh06.kata5.adapters.javalin.endpoints.GetCatalog;
import reivajh06.kata5.domain.Inventory;
import reivajh06.kata5.ports.InventoryApi;

public class JavalinInventoryApi implements InventoryApi {

	private final Javalin server;
	private final int port;
	private final Inventory inventory;

	public JavalinInventoryApi(int port, Inventory inventory) {
		this.port = port;
		this.inventory = inventory;
		server = Javalin.create(this::configureEndpoints);
	}

	private void configureEndpoints(JavalinConfig config) {
		config.routes.get("/api/inventory/catalog", new GetCatalog(inventory::catalog));
	}

	@Override
	public void start() {
		server.start(port);
	}

	@Override
	public void stop() {
		server.stop();
	}
}
