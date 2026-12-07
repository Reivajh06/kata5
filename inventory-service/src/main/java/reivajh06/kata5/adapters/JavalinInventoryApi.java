package reivajh06.kata5.adapters;

import io.javalin.Javalin;
import io.javalin.config.JavalinConfig;
import reivajh06.kata5.ports.InventoryApi;

public class JavalinInventoryApi implements InventoryApi {

	private final Javalin server;
	private final int port;

	public JavalinInventoryApi(int port) {
		this.port = port;
		server = Javalin.create(this::configureEndpoints);
	}

	private void configureEndpoints(JavalinConfig config) {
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
