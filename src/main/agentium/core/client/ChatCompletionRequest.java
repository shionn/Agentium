package agentium.core.client;

import java.util.List;

/** Requête OpenAI `/v1/chat/completions`. */
public class ChatCompletionRequest {

	private final String model;
	private final List<Object> messages; // système en tête, puis historique
	private boolean stream = false;
	private Double temperature;

	public ChatCompletionRequest(String model, List<Object> messages) {
		this.model = model;
		this.messages = messages;
	}

	public static Builder builder() {
		return new Builder();
	}

	public String getModel() {
		return model;
	}

	public List<Object> getMessages() {
		return messages;
	}

	public boolean isStream() {
		return stream;
	}

	public void setStream(boolean stream) {
		this.stream = stream;
	}

	public Double getTemperature() {
		return temperature;
	}

	public void setTemperature(Double temperature) {
		this.temperature = temperature;
	}

	/** Constructeur fluide ; les setters retournent la requête (usage interne). */
	public static final class Builder {
		private String model;
		private List<Object> messages;
		private boolean stream = false;
		private Double temperature;

		public Builder() {
		}

		public Builder(String model) {
			this.model = model;
		}

		public Builder messages(List<Object> messages) {
			this.messages = messages;
			return this;
		}

		public Builder stream(boolean stream) {
			this.stream = stream;
			return this;
		}

		public Builder temperature(Double temperature) {
			this.temperature = temperature;
			return this;
		}

		public ChatCompletionRequest build() {
			ChatCompletionRequest req = new ChatCompletionRequest(model, messages);
			req.setStream(stream);
			if (temperature != null)
				req.setTemperature(temperature);
			return req;
		}
	}

}
