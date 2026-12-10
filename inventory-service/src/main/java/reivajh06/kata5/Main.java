package reivajh06.kata5;

import reivajh06.kata5.ports.ServiceApi;

public class Main {

	public static void main(String[] args) {
		ServiceApi api = new JavalinInventoryApi(
				args.length == 1 ?
						Integer.parseInt(args[0])
						: 5000,
				SampleInventory.create()
		);

		api.start();
	}
}
