package agentium.core.chat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.e4.core.contexts.IEclipseContext;
import org.eclipse.ui.preferences.ScopedPreferenceStore;
import org.osgi.framework.FrameworkUtil;

import agentium.core.client.ChatCompletionRequest;
import agentium.core.client.LlmClient;
import agentium.core.client.LlmClient.StreamingEvent;
import agentium.core.config.Settings;
import agentium.core.mode.Mode;
import agentium.core.model.ChatMessage;
import agentium.core.request.RequestAssembler;
import jakarta.annotation.PostConstruct;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;

/**
 * Service de chat en streaming : encapsule {@link Settings}, le {@link LlmClient} et l'assemblage des messages.
 * La génération est lue token-par-token (SSE) ; chaque delta est renvoyé au caller via un callback, ce qui permet
 * un rendu incrémental dans l'UI et une interruption propre par stopCurrentRequest().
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

	/** Lance une génération en streaming ; chaque delta arrive via onDelta. */
	public void chat(String userMessage, List<ChatMessage> history, Consumer<StreamingEvent> onDelta) throws Exception {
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
			.stream(true)
			.build();
		client.stream(request, onDelta); // rendu live : chaque chunk est émis dès réception (rendu token-par-token)
	}

	/** Annule la requête de génération en cours (bouton Stop : coupe le socket, garde l'historique accumulé). */
	public void stopCurrentRequest() { client.stopCurrentRequest(); }

}
