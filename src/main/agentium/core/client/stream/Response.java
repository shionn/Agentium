package agentium.core.client.stream;

/**
 * Modèle de données d'une réponse assemblée : un seul type actif par instance.
 * Une {@code Response} est soit un raisonnement, soit du contenu, soit un appel d'outil —
 * jamais plusieurs natures mélangées ; si le type change au cours du flux, une nouvelle
 * {@code Response} est ajoutée à la liste (jamais de remplacement).
 */
public class Response {

	public enum Type { REASONING, CONTENT, TOOL_CALL }

	// EXACTEMENT UN champ non-null par réponse :
	private String reasoningContent; // type = REASONNING  → seule cette ligne remplie
	private String content;          // type = CONTENU     → seule cette ligne remplie
	private Sse.Choice.Delta.ToolCall toolCall;       // type = OUTIL        → seul cet objet présent

	public Response(Type type, String reasoningContent, String content, Sse.Choice.Delta.ToolCall toolCall) {
		this.type = type;
		this.reasoningContent = reasoningContent;
		this.content = content;
		this.toolCall = toolCall;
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
}
