package agentium.core.model.request.builder;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.e4.core.di.annotations.Creatable;

import agentium.core.config.Settings;
import agentium.core.context.Context;
import agentium.core.model.request.Content;
import agentium.core.model.request.Message;
import agentium.core.model.request.Request;
import agentium.core.model.request.Tool;
import agentium.core.model.request.Tool.Function;
import agentium.core.model.request.Tool.Function.Parameters;
import agentium.core.prompt.PromptReader;
import agentium.core.session.SessionStore;
import agentium.core.tool.ITool;
import jakarta.inject.Inject;

@Creatable
public class RequestBuilder {

	private Settings settings;
	private PromptReader promptReader;
	private String previousProject = null;
	private String previousFile = null;
	private SessionStore sessionStore;

	@Inject
	public RequestBuilder(SessionStore sessionStore, PromptReader promptReader, Settings settings) {
		this.sessionStore = sessionStore;
		this.settings = settings;
		this.promptReader = promptReader;
	}

	public Request build(String userMessage) throws IOException {
		if (userMessage != null) {
			sessionStore.getCurrentSession().add(buildUserMessage(userMessage));
		}

		List<Message> messages = new ArrayList<Message>();
		messages.add(new Message("system", Content.builder().text(promptReader.readSystemPrompt()).build()));
		messages.add(new Message("user", Content.builder().text(promptReader.readUserPrompt()).build()));
		messages.addAll(sessionStore.getCurrentSession().messages());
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

	private Message buildUserMessage(String userMessage) {
		List<Content> messages = new ArrayList<Content>();
		String project = Context.getInstance().getProjectName();
		String file = Context.getInstance().getResourcePath();
		if (project != previousProject || file != previousFile) {
			StringBuilder text = new StringBuilder().append("context:[");
			if (project != null) {
				text.append("PROJECT:").append(project);
				if (file != null) {
					text.append(",").append("FILE:").append(file);
				}
			}
			text.append("]");
			messages.add(Content.builder().text(text.toString()).build());
			previousProject = project;
			previousFile = file;
		}
		messages.add(Content.builder().text(userMessage).build());
		return new Message("user", messages, null);
	}


	public void clear() {
		this.previousProject = null;
		this.previousFile = null;
	}
}
