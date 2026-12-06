package agentium.core.model.request.builder;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.e4.core.di.annotations.Creatable;

import agentium.core.chat.History;
import agentium.core.config.Settings;
import agentium.core.model.request.Message;
import agentium.core.model.request.Request;
import agentium.core.model.request.Tool;
import agentium.core.model.request.Content.TextContent;
import agentium.core.model.request.Tool.Function;
import agentium.core.model.request.Tool.Function.Parameters;
import agentium.core.model.request.Tool.Function.Parameters.Parameter;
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
		Map<String, Parameter> properties = new HashMap<>();
		properties.put("path", Parameter
				.builder()
				.string()
				.description("Relative file path")
				.pattern("^[A-Za-z0-9_/.\\-$]+$")
				.build());
		return new Tool("function",
				new Function("readFile", "Reads a file from the project and returns its formatted content.",
						new Parameters(properties)));
	}

	private Tool buildTool2() {
		Map<String, Parameter> properties = new HashMap<>();
		properties.put("bar", Parameter.builder().string().description("une variable utilisé par foo").build());
		return new Tool("function", new Function("foo", "fait un truc.", new Parameters(properties)));
	}
}
