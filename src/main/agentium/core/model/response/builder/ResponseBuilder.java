package agentium.core.model.response.builder;

import java.util.ArrayList;
import java.util.List;

import agentium.core.model.response.Response;
import agentium.core.model.response.sse.Sse;
import agentium.core.model.response.sse.Sse.Choice;
import agentium.core.model.response.sse.Sse.Choice.Delta;
import agentium.core.model.response.sse.Sse.Choice.Delta.ToolCall;

/**
 * Agrège les fragments SSE OpenAI en une liste de réponses concaténées : chaque
 * chunk (texte, raisonnement ou appel d'outil) devient une {@link Response}
 * ajoutée à la liste interne ; si le type change au cours du flux, une nouvelle
 * {@code Response} est créée (jamais de remplacement).
 *
 * <p>
 * Coexiste en parallèle du rendu live : ne remplace pas l'intégration existante
 * dans LlmClient. C'est l'utilisateur qui intègre ce composant
 * ({@code new ResponseBuilder().onSse(event)}).
 * </p>
 */
public class ResponseBuilder {

	private final List<Response> responses = new ArrayList<>();

	public int size() {
		return responses.size();
	}

	public List<Response> getResponses() {
		return responses;
	}

	/**
	 * Décodé chaque choix, chaque delta non-vide en une/plusieurs {@link Response},
	 * puis les ajoute.
	 */
	public void onSse(Sse sse) {
		if (!sse.isDone()) {
			for (Choice choice : sse.getChoices()) {
				if (choice.getFinishReason() != null) {
					// TODO
					// data:
					// {"choices":[{"finish_reason":"stop","index":0,"delta":{}}],"created":1796663618,"id":"chatcmpl-ZISqH218brd1fwD8KHjL6G5GkEBzRbsr","model":"Nemotron-3.5-Bolt-E4B-Q8","system_fingerprint":"b13004-a105b1924","object":"chat.completion.chunk","timings":{"cache_n":11002,"prompt_n":1797,"prompt_ms":663.109,"prompt_per_token_ms":0.3690089037284363,"prompt_per_second":2709.961710668985,"predicted_n":1913,"predicted_ms":12244.841,"predicted_per_token_ms":6.404205543933054,"predicted_per_second":156.14739301228983,"draft_n":3031,"draft_n_accepted":1479}}
				}
				if (choice.getDelta().getContent() != null) {
					appendContent(choice.getDelta());
				}
				if (choice.getDelta().getReasoningContent() != null) {
					appendReasoningContent(choice.getDelta());
				}
				if (choice.getDelta().getToolCalls() != null) {
					appendToolCalls(choice.getDelta());
				}
			}
		}
	}

	private void appendContent(Delta delta) {
		if (responses.isEmpty() || responses.getLast().getType() != Response.Type.CONTENT) {
			Response response = new Response(Response.Type.CONTENT);
			response.setContent(delta.getContent());
			responses.add(response);
		} else {
			Response response = responses.getLast();
			response.setContent(response.getContent() + delta.getContent());
		}
	}

	private void appendReasoningContent(Delta delta) {
		if (responses.isEmpty() || responses.getLast().getType() != Response.Type.REASONING) {
			Response response = new Response(Response.Type.REASONING);
			response.setReasoningContent(delta.getReasoningContent());
			responses.add(response);
		} else {
			Response response = responses.getLast();
			response.setReasoningContent(response.getReasoningContent() + delta.getReasoningContent());
		}
	}

	private void appendToolCalls(Sse.Choice.Delta delta) {
		if (responses.isEmpty() || responses.getLast().getType() != Response.Type.TOOL_CALL) {
			Response response = new Response(Response.Type.TOOL_CALL);
			response.setToolCall(delta.getToolCalls().get(0));
			responses.add(response);
		} else {
			ToolCall toolCall = responses.getLast().getToolCall();
			toolCall
					.getFunction()
					.setArguments(toolCall.getFunction().getArguments()
							+ delta.getToolCalls().get(0).getFunction().getArguments());
			toolCall.getFunction().setArguments(toolCall.getFunction().getArguments().replaceAll("\\}\\{", ","));
		}

	}

}
