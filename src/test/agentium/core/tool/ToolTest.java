package agentium.core.tool;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.osgi.framework.launch.Framework;
import org.osgi.framework.launch.FrameworkFactory;

public class ToolTest {
	
	private static Framework framework;

	@BeforeAll
	static void startContainer() throws Exception {
		// 1. Charger le FrameworkFactory via ServiceLoader
		FrameworkFactory factory = ServiceLoader.load(FrameworkFactory.class).iterator().next();
		// 2. Créer le framework avec un storage isolé
		Map<String, String> config = new HashMap<>();
		config.put("org.osgi.storage", "osgi/storage-test");
		config.put("org.osgi.bundles", "osgi/bundles");
		framework = factory.newFramework(config);
		// 3. Démarrer
		framework.init();
		framework.start();
		// 4. À partir de là, Platform est résolu, Platform.getLog(...) fonctionne
	}

	@Test
	public void testToolRequiredParameters() {
		for (ITool tool: Tool.values()) {
			Set<String> parameters = tool.getParameters().keySet();
			for (String required : tool.getRequiredParameters()) {
				assertTrue(parameters.contains(required));
			}
		}
	}

	@AfterAll
	static void stopContainer() throws Exception {
		if (framework != null)
			framework.stop();
	}

}
