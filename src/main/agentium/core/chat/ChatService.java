package agentium.core.chat;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.eclipse.e4.core.di.annotations.Creatable;

import com.google.gson.Gson;

import agentium.core.client.LlmClient;
import agentium.core.config.Settings;
import agentium.core.model.request.builder.RequestBuilder;
import agentium.core.model.response.Response;
import agentium.core.model.response.Response.Type;
import agentium.core.model.response.sse.Sse;
import agentium.core.tool.ITool;
import agentium.core.tool.Tool;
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
	private Settings settings;

	@Inject
	public void init(LlmClient client, RequestBuilder requestBuilder, History history, Settings settings) {
		this.client = client;
		this.requestBuilder = requestBuilder;
		this.history = history;
		this.settings = settings;
	}

	public List<String> listModels() throws IOException, InterruptedException {
		return client.listModels();
	}

	public List<Response> chat(String userMessage, Consumer<Sse> onDelta) throws Exception {
		List<Response> responses = client.stream(requestBuilder.build(userMessage), sse -> onDelta(sse, onDelta));
		history.addToHistory(responses);
		if (callTool(responses)) {
			responses.addAll(chat(null, onDelta));
		}
		return responses;
	}

	private boolean callTool(List<Response> responses) {
		boolean haveTool = false;
		for (Response response : responses) {
			if (response.getType() == Type.TOOL_CALL) {
				haveTool = true;
				String rawArguments = response.getToolCall().getFunction().getArguments();
				try {
					@SuppressWarnings("unchecked")
					Map<String, Object> parameters = new Gson()
							.fromJson(rawArguments, HashMap.class);
					ITool tool = Tool.fromName(response.getToolCall().getFunction().getName());
					if (!tool.getModes().contains(settings.getMode())) {
						throw new IllegalStateException(
								"You are not allowed to call " + tool.getName() + " in mode " + settings.getMode());
					}
					String result = tool.doTooling(parameters);
					history.addToolMessage(response.getToolCall().getId(), result);
				} catch (com.google.gson.stream.MalformedJsonException | com.google.gson.JsonParseException e) {
					response.getToolCall().getFunction().setArguments("{}");
					history.addToolMessage(response.getToolCall().getId(), "ERROR: the tool call arguments are not valid JSON ("
							+ e.getMessage() + "). Received arguments : " + rawArguments + ". "
							+ "Re-issue the tool call with well-formed JSON arguments.");
				} catch (Exception e) {
					history.addToolMessage(response.getToolCall().getId(), e.getMessage());
				}
			}
		}
		return haveTool;
	}

	public void onDelta(Sse sse, Consumer<Sse> delegate) {
		delegate.accept(sse);
	}

	public void stopCurrentRequest() { client.stopCurrentRequest(); }

	public void clearHistory() {
		this.history.clear();
		this.requestBuilder.clear();
	}


}
