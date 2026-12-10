package reivajh06.kata5;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reivajh06.kata5.domain.model.Component;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PcBuilderApiTest {

	private final HttpClient client = HttpClient.newHttpClient();
	private JavalinPcBuilderApi api;
	private int port;

	@BeforeEach
	void start() throws IOException {
		port = freePort();
		api = new JavalinPcBuilderApi(port);
		api.start();
	}

	@AfterEach
	void stop() {
		api.stop();
	}

	@Test
	void empty_build_costs_nothing() throws Exception {
		HttpResponse<String> response = evaluate(List.of());

		assertEquals(200, response.statusCode());
		assertEquals(0, JsonHandler.deserialize(response.body(), Evaluation.class).totalPrice());
	}

	@Test
	void total_price_is_the_sum_of_the_build() throws Exception {
		List<Component> build = SampleInventory.create().catalog().subList(0, 3);
		double expected = build.stream().mapToDouble(Component::price).sum();

		Evaluation evaluation = JsonHandler.deserialize(evaluate(build).body(), Evaluation.class);

		assertEquals(expected, evaluation.totalPrice(), 0.001);
	}

	@Test
	void same_build_gives_the_same_evaluation() throws Exception {
		List<Component> build = SampleInventory.create().catalog().subList(0, 5);

		assertEquals(evaluate(build).body(), evaluate(build).body());
	}

	@Test
	void evaluation_is_tagged_with_a_builder_replica() throws Exception {
		String node = evaluate(List.of()).headers().firstValue("X-Node").orElseThrow();

		assertTrue(node.startsWith("builder-"), node);
	}

	private HttpResponse<String> evaluate(List<Component> build) throws Exception {
		return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/evaluate"))
						.POST(HttpRequest.BodyPublishers.ofString(JsonHandler.serialize(build)))
						.build(),
				HttpResponse.BodyHandlers.ofString());
	}

	private static int freePort() throws IOException {
		try (ServerSocket socket = new ServerSocket(0)) {
			return socket.getLocalPort();
		}
	}
}
