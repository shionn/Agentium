package agentium.core.chat;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.e4.core.di.annotations.Creatable;

import agentium.core.model.request.Content;
import agentium.core.model.request.Message;
import agentium.core.model.response.Response;
import jakarta.inject.Singleton;

@Creatable
@Singleton
public class History {
	private List<Message> history = new ArrayList<Message>();

	public void addToHistory(List<Response> responses) {
		for (Response response : responses) {
			switch (response.getType()) {
			case FINISH:
				// Nothing to DO
				break;
			case CONTENT:
				history.add(new Message("assistant", new Content.TextContent(response.getContent())));
				break;
			case REASONING:
				history.add(new Message("assistant", new Content.TextContent(response.getReasoningContent())));
				break;
			case TOOL_CALL:
				history.add(new Message("assistant", response.getToolCall()));
				break;
			default:
				throw new IllegalArgumentException("Unexpected value: " + response.getType());
			}
		}
	}

	public void addToolMessage(String toolCallId, String content) {
		history.add(new Message("tool", toolCallId, new Content.TextContent(content)));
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
