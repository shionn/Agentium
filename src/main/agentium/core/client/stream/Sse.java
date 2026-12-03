package agentium.core.client.stream;

import java.util.List;

import com.google.gson.annotations.SerializedName;

/**
 * Représentation POJO stricte d'un événement SSE OpenAI.
 * 
 * @see <a href=
 *      "https://platform.openai.com/docs/api-reference/chat/streaming">OpenAI
 *      Streaming API</a>
 */
public class Sse {

	@SerializedName("id")
	private String id;

	@SerializedName("choices")
	private List<Choice> choices;

	@SerializedName("finish_reason")
	private String finishReason;

	private boolean done;

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public List<Choice> getChoices() {
		return choices;
	}

	public void setChoices(List<Choice> choices) {
		this.choices = choices;
	}

	public String getFinishReason() {
		return finishReason;
	}

	public void setFinishReason(String finishReason) {
		this.finishReason = finishReason;
	}

	public void setDone(boolean done) {
		this.done = done;
	}

	public boolean isDone() {
		return done;
	}

	/**
	 * Concaténation du contenu et du raisonnement pour le rendu final.
	 * Retourne reasoning_content + content si présents.
	 */
	public String renderedText() {
		StringBuilder sb = new StringBuilder();
		if (choices != null && !choices.isEmpty()) {
			Sse.Delta delta = choices.get(0).getDelta();
			if (delta.getReasoningContent() != null) {
				sb.append(delta.getReasoningContent());
			}
			if (delta.getContent() != null) {
				sb.append(delta.getContent());
			}
		}
		return sb.toString();
	}

	/**
	 * Une option dans un choix de réponse (généralement un seul élément).
	 */
	public static class Choice {

		@SerializedName("delta")
		private Delta delta;

		@SerializedName("finish_reason")
		private String finishReason;

		public Delta getDelta() {
			return delta;
		}

		public void setDelta(Delta delta) {
			this.delta = delta;
		}

		public String getFinishReason() {
			return finishReason;
		}

		public void setFinishReason(String finishReason) {
			this.finishReason = finishReason;
		}

	}

	/**
	 * Delta de contenu pour le streaming incrémental. Peut contenir `content`
	 * (réponse) et/ou `reasoning_content` (raisonnement).
	 */
	public static class Delta {

		@SerializedName("content")
		private String content;

		@SerializedName("reasoning_content")
		private String reasoningContent;

		public String getContent() {
			return content;
		}

		public void setContent(String content) {
			this.content = content;
		}

		public String getReasoningContent() {
			return reasoningContent;
		}

		public void setReasoningContent(String reasoningContent) {
			this.reasoningContent = reasoningContent;
		}

	}

}
