package reivajh06.kata5.adapters;

import io.javalin.Javalin;
import io.javalin.config.JavalinConfig;
import io.javalin.http.HttpStatus;
import reivajh06.kata5.ports.ServiceApi;

import java.net.InetAddress;
import java.net.UnknownHostException;

public abstract class JavalinServiceApi implements ServiceApi {

	private Javalin server;
	private final int port;
	private final String serviceName;
	private final String nodeId;
	private ConsulRegistration consul;

	public JavalinServiceApi(int port, String serviceName) {
		this.port = port;
		this.serviceName = serviceName;
		this.nodeId = env("NODE_ID", serviceName + "-" + localHost().getHostName());
	}

	private void setupEndpoints(JavalinConfig config) {
		config.routes.before(ctx -> ctx.header("X-Node", nodeId));
		config.routes.get("/health", ctx -> ctx.status(HttpStatus.OK));
		configureEndpoints(config);
	}

	protected abstract void configureEndpoints(JavalinConfig config);

	@Override
	public void start() {
		server = Javalin.create(this::setupEndpoints)
				.start(port);
		Runtime.getRuntime().addShutdownHook(new Thread(this::stop));

		String consulUrl = System.getenv("CONSUL_URL");
		if (consulUrl == null) return; // running locally without Consul

		consul = new ConsulRegistration(consulUrl, nodeId);
		consul.register(serviceName, env("SERVICE_ADDRESS", localHost().getHostAddress()), port);
	}

	@Override
	public void stop() {
		if (consul != null) {
			try {
				consul.deregister();
			} catch (IllegalStateException e) {
				System.err.println("Could not deregister " + nodeId + ": " + e.getMessage());
			}
		}
		server.stop();
	}

	private static String env(String name, String fallback) {
		String value = System.getenv(name);
		return value == null || value.isBlank() ? fallback : value;
	}

	private static InetAddress localHost() {
		try {
			return InetAddress.getLocalHost();
		} catch (UnknownHostException e) {
			throw new IllegalStateException("Cannot resolve local host", e);
		}
	}
}
