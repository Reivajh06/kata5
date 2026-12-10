package reivajh06.kata5.adapters;

import io.javalin.config.JavalinConfig;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

class JavalinServiceApiTest {

	private final HttpClient client = HttpClient.newHttpClient();
	private JavalinServiceApi api;
	private int port;

	@BeforeEach
	void start() throws IOException {
		port = freePort();
		api = new JavalinServiceApi(port, "sample") {
			@Override
			protected void configureEndpoints(JavalinConfig config) {
				config.routes.get("/api/sample", ctx -> ctx.result("hi"));
			}
		};
		api.start();
	}

	@AfterEach
	void stop() {
		api.stop();
	}

	@Test
	void health_answers_ok_so_consul_marks_the_replica_as_passing() throws Exception {
		assertEquals(200, get("/health").statusCode());
	}

	@Test
	void every_response_says_which_replica_answered() throws Exception {
		HttpResponse<String> health = get("/health");
		HttpResponse<String> endpoint = get("/api/sample");

		String node = endpoint.headers().firstValue("X-Node").orElseThrow();
		assertTrue(node.startsWith("sample-"), node);
		assertEquals(node, health.headers().firstValue("X-Node").orElseThrow());
	}

	@Test
	void subclass_endpoints_are_served() throws Exception {
		assertEquals("hi", get("/api/sample").body());
	}

	private HttpResponse<String> get(String path) throws Exception {
		return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build(),
				HttpResponse.BodyHandlers.ofString());
	}

	private static int freePort() throws IOException {
		try (ServerSocket socket = new ServerSocket(0)) {
			return socket.getLocalPort();
		}
	}
}
