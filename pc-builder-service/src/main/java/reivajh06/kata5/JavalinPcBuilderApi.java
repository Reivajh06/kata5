package reivajh06.kata5;

import io.javalin.config.JavalinConfig;
import reivajh06.kata5.adapters.JavalinServiceApi;

public class JavalinPcBuilderApi extends JavalinServiceApi {

	public JavalinPcBuilderApi(int port) {
		super(port);
	}

	protected void configureEndpoints(JavalinConfig config) {

	}
}
