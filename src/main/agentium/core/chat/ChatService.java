package agentium.core.chat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.e4.core.contexts.IEclipseContext;
import org.eclipse.ui.preferences.ScopedPreferenceStore;
import org.osgi.framework.FrameworkUtil;

import agentium.core.client.ChatCompletionRequest;
import agentium.core.client.LlmClient;
import agentium.core.config.Settings;
import agentium.core.mode.Mode;
import agentium.core.model.ChatMessage;
import agentium.core.request.RequestAssembler;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

/**
 * Service de chat non-streaming : encapsule {@link Settings}, le {@link LlmClient} et l'assemblage
 * des messages. Usage actuel : mode "chat simple" (lecture seule, prompt minimal, aucun outil).
 */
@Singleton
public class ChatService {

	private final RequestAssembler assembler = new RequestAssembler();

	private Settings settings;
	private LlmClient client;

	@Inject
	@PostConstruct
	public void init(IEclipseContext eclipseContext) {
		settings = new Settings(new ScopedPreferenceStore(InstanceScope.INSTANCE, String.valueOf(FrameworkUtil.getBundle(getClass()).getBundleId())));
		client = new LlmClient(settings);
	}

	public String sendMessage(String userMessage) throws Exception {
		List<ChatMessage> history = new ArrayList<>();
		String reply = chat(userMessage, history);
		history.add(new ChatMessage());
		history.get(history.size() - 1).setRole("user");
		history.get(history.size() - 1).setContent(userMessage);
		return reply;
	}

	public String chat(String userMessage, List<ChatMessage> history) throws Exception {
		List<Object> messages = new ArrayList<>();
		messages.add(Map.of("role", "system", "content", assembler.systemPrompt(Mode.Ask))); // prompt minimal : aucun contexte/skill injecté
		for (ChatMessage m : history) {
			if ("user".equals(m.getRole())) {
				messages.add(Map.of("role", "user", "content", m.getContent()));
			} else if ("assistant".equals(m.getRole())) {
				messages.add(Map.of("role", "assistant", "content", m.getContent()));
			} else {
				messages.add(Map.of("role", "user", "content", m.getContent()));
			}
		}

		ChatCompletionRequest request = new ChatCompletionRequest.Builder(settings.getModel())
			.messages(messages)
			.build();
		return client.chat(request);
	}

}
