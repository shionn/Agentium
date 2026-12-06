package agentium.core.client.stream;

import java.util.ArrayList;
import java.util.List;

/**
 * Agrège les fragments SSE OpenAI en une liste de réponses concaténées : chaque chunk (texte,
 * raisonnement ou appel d'outil) devient une {@link Response} ajoutée à la liste interne ; si le
 * type change au cours du flux, une nouvelle {@code Response} est créée (jamais de remplacement).
 *
 * <p>Coexiste en parallèle du rendu live : ne remplace pas l'intégration existante dans LlmClient.
 * C'est l'utilisateur qui intègre ce composant ({@code new ResponseBuilder().onSse(event)}).</p>
 */
public class ResponseBuilder {

	private final List<Response> responses = new ArrayList<>();

	/** Nombre de réponses assemblées à cet instant. */
	public int size() {
		return responses.size();
	}

	/** Réponses assemblées dans l'ordre d'apparition (le dernier est le signal de fin `[DONE]`). */
	public List<Response> getResponses() {
		return responses;
	}

	/** Décodé chaque choix, chaque delta non-vide en une/plusieurs {@link Response}, puis les ajoute. */
	public void onSse(Sse sse) {
		if (sse == null || sse.getChoices() == null) return;
		for (Sse.Choice choice : sse.getChoices()) {
			Sse.Choice.Delta delta = choice != null ? choice.getDelta() : null;
			if (delta == null) continue;
			if (delta.getContent() != null) addResponse(new Response(Response.Type.CONTENT, null, delta.getContent(), null));
			if (delta.getReasoningContent() != null) {
				addResponse(new Response(Response.Type.REASONING, delta.getReasoningContent(), null, null));
			}
			appendToolCalls(delta);
		}
	}

	private void appendToolCalls(Sse.Choice.Delta delta) {
		if (delta.getToolCalls() == null) return;
		for (Sse.Choice.Delta.ToolCall toolCall : delta.getToolCalls()) {
			responses.add(new Response(Response.Type.TOOL_CALL, null, null, toolCall));
		}
	}

	private void addResponse(Response response) {
		if (response == null) return;
		responses.add(response);
	}
}
