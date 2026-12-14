package agentium.core.model.response;

import agentium.core.model.response.sse.Sse;

/**
 * Modèle de données d'une réponse assemblée : un seul type actif par instance.
 * Une {@code Response} est soit un raisonnement, soit du contenu, soit un appel d'outil —
 * jamais plusieurs natures mélangées ; si le type change au cours du flux, une nouvelle
 * {@code Response} est ajoutée à la liste (jamais de remplacement).
 */
public class Response {


	public static enum Type {
		REASONING,
		CONTENT,
		TOOL_CALL, FINISH
	}

	public static enum FinishReason {
		STOP, TOOL_CALLS, LENGTH, CONTENT_FILTER
	}

	// EXACTEMENT UN champ non-null par réponse :
	private String reasoningContent; // type = REASONNING  → seule cette ligne remplie
	private String content;          // type = CONTENU     → seule cette ligne remplie
	private Sse.Choice.Delta.ToolCall toolCall;       // type = OUTIL        → seul cet objet présent
	private FinishReason finishReason;

	public Response(Type type) {
		this.type = type;
	}

	private Type type;

	public Type getType() {
		return type;
	}

	public void setType(Type type) {
		this.type = type;
	}

	public String getReasoningContent() {
		return reasoningContent;
	}

	public void setReasoningContent(String reasoningContent) {
		this.reasoningContent = reasoningContent;
	}

	public String getContent() {
		return content;
	}

	public void setContent(String content) {
		this.content = content;
	}

	public Sse.Choice.Delta.ToolCall getToolCall() {
		return toolCall;
	}

	public void setToolCall(Sse.Choice.Delta.ToolCall toolCall) {
		this.toolCall = toolCall;
	}

	public void setFinishReason(FinishReason finishReason) {
		this.finishReason = finishReason;
	}

	public FinishReason getFinishReason() {
		return finishReason;
	}
}
