package agentium.core.model;

import java.util.List;

import com.google.gson.annotations.SerializedName;

/** Requête `/v1/chat/completions`. DTO immuable sérialisable Gson. */
public class Request {

	@SerializedName("model")
	private String model;
	@SerializedName("messages")
	private List<Message> messages;
	@SerializedName("temperature")
	private Double temperature;
	@SerializedName("stream")
	private Boolean stream;
	@SerializedName("max_tokens")
	private Integer maxTokens;
	@SerializedName("top_p")
	private Double topP;
	@SerializedName("stop")
	private List<String> stop;

	public static Builder builder() {
		return new Builder();
	}

	public String getModel() {
		return model;
	}

	public void setModel(String model) {
		this.model = model;
	}

	public List<Message> getMessages() {
		return messages;
	}

	public void setMessages(List<Message> messages) {
		this.messages = messages;
	}

	public Double getTemperature() {
		return temperature;
	}

	public void setTemperature(Double t) {
		this.temperature = t;
	}

	public Boolean isStream() {
		return stream;
	}

	public void setStream(Boolean s) {
		this.stream = s;
	}

	public Integer getMaxTokens() {
		return maxTokens;
	}

	public void setMaxTokens(Integer n) {
		this.maxTokens = n;
	}

	public Double getTopP() {
		return topP;
	}

	public void setTopP(Double p) {
		this.topP = p;
	}

	public List<String> getStop() {
		return stop;
	}

	public void setStop(List<String> s) {
		this.stop = s;
	}

	public static final class Builder {
		private String model;
		private List<Message> messages;
		private Double temperature;
		private Boolean stream = true;
		private Integer maxTokens;
		private Double topP;
		private List<String> stop;

		public Builder() {
		}

		public Builder model(String m) {
			this.model = m;
			return this;
		}

		public Builder messages(List<Message> m) {
			this.messages = m;
			return this;
		}

		public Builder temperature(Double t) {
			this.temperature = t;
			return this;
		}

		public Builder stream(Boolean s) {
			this.stream = s;
			return this;
		}

		public Builder maxTokens(Integer n) {
			this.maxTokens = n;
			return this;
		}

		public Builder topP(Double p) {
			this.topP = p;
			return this;
		}

		public Builder stop(List<String> s) {
			this.stop = s;
			return this;
		}

		public Request build() {
			if (messages == null || messages.isEmpty())
				throw new IllegalStateException("messages non vide requis");
			Request req = new Request();
			req.model = model;
			req.messages = messages;
			req.temperature = temperature;
			req.stream = stream != null ? stream : false;
			req.maxTokens = maxTokens;
			req.topP = topP;
			req.stop = stop;
			return req;
		}
	}

	/** Message rôle/content pour l'endpoint. */
	public static class Message {
		@SerializedName("role")
		private String role;
		@SerializedName("content")
		private List<Content> content;

		public Message(String role, List<Content> content) {
			this.role = role;
			this.content = content;
		}

		public Message(String role, Content content) {
			this(role, List.of(content));
		}

		public String getRole() {
			return role;
		}

		public void setRole(String role) {
			this.role = role;
		}

		public List<Content> getContent() {
			return content;
		}

		public void setContent(List<Content> content) {
			this.content = content;
		}
	}

	public abstract static class Content {
		@SerializedName("type")
		private String type;

		protected Content(String type) {
			this.type = type;
		}

		public String getType() {
			return type;
		}

		public void setType(String type) {
			this.type = type;
		}
	}

	public static class TextContent extends Content {
		@SerializedName("text")
		private String text;

		public TextContent(String text) {
			super("text");
			this.text = text;
		}

		public void setText(String text) {
			this.text = text;
		}

		public String getText() {
			return text;
		}
	}

}
