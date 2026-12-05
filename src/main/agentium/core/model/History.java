package agentium.core.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.eclipse.e4.core.di.annotations.Creatable;

import agentium.core.client.stream.Sse;
import agentium.core.client.stream.Sse.Choice;
import agentium.core.client.stream.Sse.Delta;
import agentium.core.model.Content.TextContent;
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
			Message message = history.get(history.size() - 1);
			if (!"assistant".equals(message.getRole())) {
				message = new Message("assistant", new Content.TextContent(""));
				history.addLast(message);
			}
			String delta = sse
					.getChoices()
					.stream()
					.map(Choice::getDelta)
					.map(Delta::getReasoningContent)
					.filter(Objects::nonNull)
					.reduce("", (a, b) -> a + b);
			delta += sse
					.getChoices()
					.stream()
					.map(Choice::getDelta)
					.map(Delta::getContent)
					.filter(Objects::nonNull)
					.reduce("", (a, b) -> a + b);
			TextContent content = (TextContent) message.getContent().get(0);
			content.setText(content.getText() + delta);
		}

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
