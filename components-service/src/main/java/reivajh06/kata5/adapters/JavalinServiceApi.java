package reivajh06.kata5.adapters;

import io.javalin.Javalin;
import io.javalin.config.JavalinConfig;
import reivajh06.kata5.ports.ServiceApi;

public abstract class JavalinServiceApi implements ServiceApi {

	private Javalin server;
	private final int port;

	public JavalinServiceApi(int port) {
		this.port = port;
	}

	protected abstract void configureEndpoints(JavalinConfig config);

	@Override
	public void start() {
		server = Javalin.create(this::configureEndpoints)
				.start(port);
	}

	@Override
	public void stop() {
		server.stop();
	}
}
