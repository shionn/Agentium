package agentium.core.model.response.sse;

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

	@SerializedName("timings")
	private Timings timings;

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

	public void setDone(boolean done) {
		this.done = done;
	}

	public boolean isDone() {
		return done;
	}

	public Timings getTimings() {
		return timings;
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

		public static class Delta {

			@SerializedName("content")
			private String content;

			@SerializedName("reasoning_content")
			private String reasoningContent;

			@SerializedName("tool_calls")
			private List<ToolCall> toolCalls;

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

			public List<ToolCall> getToolCalls() {
				return toolCalls;
			}

			public void setToolCalls(List<ToolCall> toolCalls) {
				this.toolCalls = toolCalls;
			}

			public static class ToolCall {
				@SerializedName("id")
				private String id;
				@SerializedName("type")
				private String type;
				@SerializedName("function")
				private Function function;

				public String getId() {
					return id;
				}

				public void setId(String id) {
					this.id = id;
				}

				public String getType() {
					return type;
				}

				public void setType(String type) {
					this.type = type;
				}

				public Function getFunction() {
					return function;
				}

				public void setFunction(Function function) {
					this.function = function;
				}

				public static class Function {
					@SerializedName("name")
					private String name;
					@SerializedName("arguments")
					private String arguments;

					public String getName() {
						return name;
					}

					public void setName(String name) {
						this.name = name;
					}

					public String getArguments() {
						return arguments;
					}

					public void setArguments(String arguments) {
						this.arguments = arguments;
					}
				}
			}
		}
	}

	public class Timings {
		@SerializedName("cache_n")
		private int cacheN;

		public int getCacheN() {
			return cacheN;
		}

	}

}
