package agentium.core.model.request.builder;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.e4.core.di.annotations.Creatable;

import agentium.core.chat.History;
import agentium.core.config.Settings;
import agentium.core.context.Context;
import agentium.core.model.request.Content;
import agentium.core.model.request.Content.TextContent;
import agentium.core.model.request.Message;
import agentium.core.model.request.Request;
import agentium.core.model.request.Tool;
import agentium.core.model.request.Tool.Function;
import agentium.core.model.request.Tool.Function.Parameters;
import agentium.core.prompt.PromptReader;
import agentium.core.tool.ITool;
import jakarta.inject.Inject;

@Creatable
public class RequestBuilder {

	private Settings settings;
	private PromptReader promptReader;
	private History history;
	private String previousProject = null;
	private String previousFile = null;

	@Inject
	public RequestBuilder(History history, PromptReader promptReader, Settings settings) {
		this.history = history;
		this.settings = settings;
		this.promptReader = promptReader;
	}

	public Request build(String userMessage) throws IOException {
		if (userMessage != null) {
			history.add(buildUserMessage(userMessage));
		}

		List<Message> messages = new ArrayList<Message>();
		messages.add(new Message("system", new TextContent(promptReader.readSystemPrompt())));
		messages.add(new Message("user", new TextContent(promptReader.readUserPrompt())));
		messages.addAll(history.list());
		return Request
				.builder()
				.model(settings.getModel())
				.messages(messages)
				.tools(buildTools())
				.stream(true)
				.build();
	}

	private List<Tool> buildTools() {
		return settings
				.getMode()
				.getTools()
				.stream()
				.map(this::buildTool)
				.toList();
	}

	private Tool buildTool(ITool source) {
		return new Tool("function", new Function(source.getName(), source.getDescription(),
				new Parameters(source.getParameters(), source.getRequiredParameters())));
	}

	// TODO : ReVoir comment fonctionne les context est-ce qu'il faut les ajouter à
	// l'historique, comment fonctionne les autres outils ?
	private Message buildUserMessage(String userMessage) {
		List<Content> messages = new ArrayList<Content>();
		String project = Context.getInstance().getProjectName();
		String file = Context.getInstance().getResourcePath();
		if (project != previousProject || file != previousFile) {
			StringBuilder text = new StringBuilder().append("context:[");
			if (project != null) {
				text.append("PROJECT:").append(project).append(",");
			}
			if (file != null) {
				text.append("FILE:").append(file);
			}
			text.append("]");
			messages.add(new TextContent(text.toString()));
			previousProject = project;
			previousFile = file;
		}
		messages.add(new TextContent(userMessage));
		return new Message("user", messages, null);
	}


	public void clear() {
		this.previousProject = null;
		this.previousFile = null;
	}
}
