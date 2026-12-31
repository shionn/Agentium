package agentium.core.mode;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;

import org.junit.jupiter.api.Test;

public class ModeTest {

	@Test
	public void testUrderPromptExists() {
		for (Mode mode : Mode.values()) {
			File file = new File("META-INF/" + mode.name().toLowerCase() + ".user.prompt.md");
			assertTrue(file.exists(), "file for "+mode+" exists");
		}
	}
}
