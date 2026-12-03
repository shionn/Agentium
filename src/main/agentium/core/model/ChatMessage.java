package agentium.core.model;

/**
 * Unité de message échangée avec l'endpoint OpenAI-compatible. Structure légère
 * : ne dépend d'aucun framework UI ni DI, donc compilable hors OSGi sans
 * annotation processor. TODO revoir enterement cette classe
 */
public class ChatMessage {

	// Rôles possibles ; la couleur et le préfixe de rendu en découlent.
	public enum Type { USER, ASSISTANT, REASONING }

	private String role;
	private Type type;
	private String content;
	private long timestamp = System.currentTimeMillis();
	public void setRole(String role) { this.role = role; }

	public String getRole() { return role; }

	public void setType(Type type) { this.type = type; }

	public Type getType() { return type; }

	public void setContent(String content) { this.content = content; }

	public String getContent() { return content; }

	public long getTimestamp() { return timestamp; }

	public void setTimestamp(long timestamp) { this.timestamp = timestamp; }

}
