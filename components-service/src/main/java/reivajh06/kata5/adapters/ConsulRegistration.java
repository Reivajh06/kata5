package reivajh06.kata5.adapters;

import reivajh06.kata5.JsonHandler;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;

public class ConsulRegistration {

	private final HttpClient http = HttpClient.newHttpClient();
	private final String consulUrl;
	private final String serviceId;

	public ConsulRegistration(String consulUrl, String serviceId) {
		this.consulUrl = consulUrl;
		this.serviceId = serviceId;
	}

	public void register(String serviceName, String address, int port) {
		put("/v1/agent/service/register", JsonHandler.serialize(Map.of(
				"ID", serviceId,
				"Name", serviceName,
				"Address", address,
				"Port", port,
				"Check", Map.of(
						"HTTP", "http://%s:%d/health".formatted(address, port),
						"Interval", "5s",
						"Timeout", "2s",
						"DeregisterCriticalServiceAfter", "1m"
				)
		)));
	}

	public void deregister() {
		put("/v1/agent/service/deregister/" + serviceId, "");
	}

	private void put(String path, String body) {
		HttpRequest request = HttpRequest.newBuilder(URI.create(consulUrl + path))
				.PUT(HttpRequest.BodyPublishers.ofString(body))
				.build();
		try {
			HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
			if (response.statusCode() != 200)
				throw new IllegalStateException("Consul %s returned %d: %s".formatted(path, response.statusCode(), response.body()));
		} catch (IOException e) {
			throw new IllegalStateException("Consul unreachable at " + consulUrl, e);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted calling Consul", e);
		}
	}
}
