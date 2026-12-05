package agentium.core.chat;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.eclipse.e4.core.di.annotations.Creatable;

import agentium.core.client.stream.Sse;
import agentium.core.client.stream.Sse.Choice;
import agentium.core.client.stream.Sse.Choice.Delta;
import agentium.core.client.stream.Sse.Choice.Delta.ToolCall;
import agentium.core.model.Content;
import agentium.core.model.Message;
import agentium.core.model.ToolExecutionRequest;
import jakarta.inject.Singleton;

@Creatable
@Singleton
public class History {
	private List<Message> history = new ArrayList<Message>();
//	private Settings settings;
//
//	@Inject
//	public History(Settings settings) {
//		this.settings = settings;
//	}


	public void onDelta(Sse sse) {
		if (!sse.isDone()) {
			Message current = history.get(history.size() - 1);

			if (!"assistant".equals(current.getRole())) {
				current = new Message("assistant", new Content.TextContent(""));
				history.addLast(current);
			}
			String text = readDeltaText(sse);
			if (!text.isEmpty()) {
				if (!"assistant".equals(current.getRole()) || current.getContent() == null) {
					current = new Message("assistant", new Content.TextContent(""));
					history.addLast(current);
				}
				current.getContent().get(0).append(text);
			}
			for (ToolCall call : sse
					.getChoices()
					.stream()
					.map(Choice::getDelta)
					.map(Delta::getToolCalls)
					.filter(Objects::nonNull)
					.flatMap(calls -> calls.stream())
					.toList()) {
				if (!"assistant".equals(current.getRole()) || current.getToolExecutionRequests() == null) {
					current = new Message("assistant", new ToolExecutionRequest(call.getId()));
					history.addLast(current);
				}
				current
						.getToolExecutionRequests()
						.get(0)
						.append(call.getFunction().getName(), call.getFunction().getArguments());
			}
		}
	}

	private String readDeltaText(Sse sse) {
		String text = sse
				.getChoices()
				.stream()
				.map(Choice::getDelta)
				.map(Delta::getReasoningContent)
				.filter(Objects::nonNull)
				.reduce("", (a, b) -> a + b);
		return text + sse
				.getChoices()
				.stream()
				.map(Choice::getDelta)
				.map(Delta::getContent)
				.filter(Objects::nonNull)
				.reduce("", (a, b) -> a + b);
	}

	public void onDelta(Delta delta) {

	}


	public void add(Message message) {
		this.history.add(message);
	}

	public void clear() {
		this.history.clear();
	}

	public boolean isEmpty() {
		return this.history.isEmpty();
	}

	public List<Message> list() {
		return this.history;
	}

}
