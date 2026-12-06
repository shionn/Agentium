package agentium.core.model.request.builder;

import java.util.Arrays;
import java.util.List;

import org.eclipse.e4.core.di.annotations.Creatable;

import agentium.core.chat.History;
import agentium.core.config.Settings;
import agentium.core.model.request.Content.TextContent;
import agentium.core.model.request.Message;
import agentium.core.model.request.Request;
import agentium.core.model.request.Tool;
import agentium.core.model.request.Tool.Function;
import agentium.core.model.request.Tool.Function.Parameters;
import agentium.core.tool.ITool;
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
		if (userMessage != null) {
			history.add(new Message("user", new TextContent(userMessage)));
		}
		return Request
				.builder()
				.model(settings.getModel())
				.messages(history.list())
				.tools(buildTools())
				.stream(true)
				.build();
	}

	private List<Tool> buildTools() {
		return Arrays.stream(agentium.core.tool.Tool.values()).map(this::buildTool).toList();
	}

	private Tool buildTool(ITool source) {
		return new Tool("function", new Function(source.getName(), source.getDescription(),
				new Parameters(source.getParameters(), source.getRequiredParameters())));
	}

}
