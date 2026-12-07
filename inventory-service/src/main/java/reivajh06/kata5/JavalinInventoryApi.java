package reivajh06.kata5;

import io.javalin.config.JavalinConfig;
import reivajh06.kata5.adapters.JavalinServiceApi;
import reivajh06.kata5.domain.Inventory;
import reivajh06.kata5.endpoints.GetCatalog;

public class JavalinInventoryApi extends JavalinServiceApi {

	private final Inventory inventory;

	public JavalinInventoryApi(int port, Inventory inventory) {
		super(port, "inventory");
		this.inventory = inventory;
	}

	protected void configureEndpoints(JavalinConfig config) {
		config.routes.get("/api/inventory/catalog", new GetCatalog(inventory::catalog));
	}
}
