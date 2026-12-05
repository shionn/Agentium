package agentium.core.model.builder;

import java.util.Arrays;
import java.util.List;

import org.eclipse.e4.core.di.annotations.Creatable;

import agentium.core.config.Settings;
import agentium.core.model.Content.TextContent;
import agentium.core.model.History;
import agentium.core.model.Message;
import agentium.core.model.Request;
import agentium.core.model.Tool;
import agentium.core.model.Tool.Function;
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
		return Arrays.asList(buildTool());
	}

	private Tool buildTool() {
		return new Tool("function", new Function("", "", null));
	}
}
