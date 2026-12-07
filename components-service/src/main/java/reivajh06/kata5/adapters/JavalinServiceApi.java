package reivajh06.kata5.adapters;

import io.javalin.Javalin;
import io.javalin.config.JavalinConfig;
import io.javalin.http.HttpStatus;
import reivajh06.kata5.ports.ServiceApi;

public abstract class JavalinServiceApi implements ServiceApi {

	private Javalin server;
	private final int port;

	public JavalinServiceApi(int port) {
		this.port = port;
	}

	private void setupEndpoints(JavalinConfig config) {
		config.routes.get("/api/health", ctx -> ctx.status(HttpStatus.OK));
		configureEndpoints(config);
	}

	protected abstract void configureEndpoints(JavalinConfig config);

	@Override
	public void start() {
		server = Javalin.create(this::setupEndpoints)
				.start(port);
	}

	@Override
	public void stop() {
		server.stop();
	}
}
