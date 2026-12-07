package reivajh06.kata5;

import io.javalin.config.JavalinConfig;
import reivajh06.kata5.adapters.JavalinServiceApi;
import reivajh06.kata5.endpoints.PostEvaluate;

public class JavalinPcBuilderApi extends JavalinServiceApi {

	public JavalinPcBuilderApi(int port) {
		super(port, "builder");
	}

	protected void configureEndpoints(JavalinConfig config) {
		config.routes.post("/api/evaluate", new PostEvaluate());
	}
}
