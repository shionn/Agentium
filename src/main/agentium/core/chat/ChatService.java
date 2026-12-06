package agentium.core.chat;

import java.io.IOException;
import java.util.List;
import java.util.function.Consumer;

import org.eclipse.e4.core.di.annotations.Creatable;

import agentium.core.client.LlmClient;
import agentium.core.config.Settings;
import agentium.core.model.request.builder.RequestBuilder;
import agentium.core.model.response.Response;
import agentium.core.model.response.sse.Sse;
import jakarta.inject.Inject;

/**
 * Service de chat en streaming : encapsule {@link Settings}, le {@link LlmClient} et l'assemblage des messages.
 * La génération est lue token-par-token (SSE) ; chaque delta est renvoyé au caller via un callback, ce qui permet
 * un rendu incrémental dans l'UI et une interruption propre par stopCurrentRequest().
 */
@Creatable
public class ChatService {

	private LlmClient client;

	private RequestBuilder requestBuilder;
	private History history;

	@Inject
	public void init(LlmClient client, RequestBuilder requestBuilder, History history) {
		this.client = client;
		this.requestBuilder = requestBuilder;
		this.history = history;
	}

	public List<String> listModels() throws IOException, InterruptedException {
		return client.listModels();
	}

	public List<Response> chat(String userMessage, Consumer<Sse> onDelta) throws Exception {
		List<Response> responses = client.stream(requestBuilder.build(userMessage), sse -> onDelta(sse, onDelta));
		history.addToHistory(responses);
		return responses;
	}

	public void onDelta(Sse sse, Consumer<Sse> delegate) {
//		history.onDelta(sse);
		delegate.accept(sse);
	}

	public void stopCurrentRequest() { client.stopCurrentRequest(); }

	public void clearHistory() {
		this.history.clear();
	}


}
