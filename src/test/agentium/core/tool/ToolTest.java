package agentium.core.tool;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import org.junit.jupiter.api.Test;

public class ToolTest {
	
	@Test
	public void testToolRequiredParameters() {
		for (ITool tool: Tool.values()) {
			Set<String> parameters = tool.getParameters().keySet();
			for (String required : tool.getRequiredParameters()) {
				assertTrue(parameters.contains(required));
			}
		}
	}

}
