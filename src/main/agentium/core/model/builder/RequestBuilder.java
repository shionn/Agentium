package agentium.core.model.builder;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.e4.core.di.annotations.Creatable;

import agentium.core.config.Settings;
import agentium.core.model.Content.TextContent;
import agentium.core.model.History;
import agentium.core.model.Message;
import agentium.core.model.Request;
import agentium.core.model.Tool;
import agentium.core.model.Tool.Function;
import agentium.core.model.Tool.Function.Parameters;
import jakarta.inject.Inject;

@Creatable
public class RequestBuilder {

	private Settings settings;
	private History history;

	@Inject
	public RequestBuilder(History history, Settings settings) {
		this.history = history;
		this.settings = settings;
	}

	public Request build(String userMessage) {
		if (history.isEmpty()) {
			history.add(new Message("system", new TextContent(settings.getMode().getPrompt())));
		}
		history.add(new Message("user", new TextContent(userMessage)));
		return Request
				.builder()
				.model(settings.getModel())
				.messages(history.list())
				.tools(buildTools())
				.stream(true)
				.build();
	}

	private List<Tool> buildTools() {
		return Arrays.asList(buildTool(), buildTool2());
	}

	private Tool buildTool() {
		HashMap<String, Object> path = new HashMap<String, Object>();
		path.put("type", "string");
		path.put("description", "Relative file path");
		path.put("pattern", "^/[A-Za-z0-9_/.\\-$]+$");
		Map<String, Object> properties = new HashMap<>();
		properties.put("path", path);
		return new Tool("function",
				new Function("readFile", "Reads a file from the project and returns its formatted content.",
						new Parameters(properties)));
	}

	private Tool buildTool2() {
		HashMap<String, Object> bar = new HashMap<String, Object>();
		bar.put("type", "string");
		bar.put("description", "un variable utilisé par foo");
		Map<String, Object> properties = new HashMap<>();
		properties.put("bar", bar);
		return new Tool("function", new Function("foo", "fait un truc.", new Parameters(properties)));
	}
}
