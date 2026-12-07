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

class InventoryApiTest {

	private final HttpClient client = HttpClient.newHttpClient();
	private JavalinInventoryApi api;
	private int port;

	@BeforeEach
	void start() throws IOException {
		port = freePort();
		api = new JavalinInventoryApi(port, SampleInventory.create());
		api.start();
	}

	@AfterEach
	void stop() {
		api.stop();
	}

	@Test
	void catalog_returns_the_sample_inventory() throws Exception {
		HttpResponse<String> response = getCatalog();

		assertEquals(200, response.statusCode());
		assertEquals(SampleInventory.create().catalog(),
				List.of(JsonHandler.deserialize(response.body(), Component[].class)));
	}

	@Test
	void catalog_answers_the_same_on_every_request() throws Exception {
		assertEquals(getCatalog().body(), getCatalog().body());
	}

	@Test
	void catalog_is_tagged_with_an_inventory_replica() throws Exception {
		String node = getCatalog().headers().firstValue("X-Node").orElseThrow();

		assertTrue(node.startsWith("inventory-"), node);
	}

	private HttpResponse<String> getCatalog() throws Exception {
		return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/inventory/catalog")).build(),
				HttpResponse.BodyHandlers.ofString());
	}

	private static int freePort() throws IOException {
		try (ServerSocket socket = new ServerSocket(0)) {
			return socket.getLocalPort();
		}
	}
}
