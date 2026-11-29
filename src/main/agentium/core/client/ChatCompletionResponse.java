package agentium.core.client;

import java.time.Instant;

/** Réponse OpenAI `/v1/chat/completions` (mode non-streaming). */
public class ChatCompletionResponse {

	private String id;
	private Instant createdAt;
	private String model;
	private int usagePromptTokens;
	private int usageCompletionTokens;
	private Choice choice;

	public void setId(String id) { this.id = id; }

	public String getId() { return id; }

	public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

	public Instant getCreatedAt() { return createdAt; }

	public void setModel(String model) { this.model = model; }

	public String getModel() { return model; }

	public void setUsagePromptTokens(int usagePromptTokens) { this.usagePromptTokens = usagePromptTokens; }

	public int getUsagePromptTokens() { return usagePromptTokens; }

	public void setUsageCompletionTokens(int usageCompletionTokens) {
		this.usageCompletionTokens = usageCompletionTokens;
	}

	public int getUsageCompletionTokens() { return usageCompletionTokens; }

	public void setChoice(Choice choice) { this.choice = choice; }

	public Choice getChoice() { return choice; }

	/** Un message retourné dans `choices`. Contient le contenu + éventuelles métadonnées. */
	public static class Choice {
		private Integer index;
		private Message message;
		private String finishReason;

		public void setIndex(Integer index) { this.index = index; }

		public Integer getIndex() { return index; }

		public void setMessage(Message message) { this.message = message; }

		public Message getMessage() { return message; }

		public void setFinishReason(String finishReason) { this.finishReason = finishReason; }

		public String getFinishReason() { return finishReason; }
	}

	/** Contenu (et métadonnées optionnelles) d'un choix. */
	public static class Message {
		private String role;
		private String content;
		private java.util.Map<String, Object> toolCalls;

		public void setRole(String role) { this.role = role; }

		public String getRole() { return role; }

		public void setContent(String content) { this.content = content; }

		public String getContent() { return content; }

		public java.util.Map<String, Object> getToolCalls() { return toolCalls; }

		public void setToolCalls(java.util.Map<String, Object> toolCalls) {
			this.toolCalls = toolCalls;
		}
	}

}
