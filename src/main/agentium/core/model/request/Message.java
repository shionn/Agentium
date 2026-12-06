package agentium.core.model.request;

import java.util.List;

import com.google.gson.annotations.SerializedName;

import agentium.core.model.response.sse.Sse.Choice.Delta.ToolCall;

/** Message rôle/content pour l'endpoint. */
public class Message {
	@SerializedName("role")
	private String role;
	@SerializedName("content")
	private List<Content> content;
	@SerializedName("tool_calls")
	private List<ToolCall> toolCalls;
	@SerializedName("tool_call_id")
	private String toolCallId;

	public Message(String role, List<Content> content, List<ToolCall> toolCalls) {
		this.role = role;
		this.content = content;
		this.toolCalls = toolCalls;
	}

	public Message(String role, Content content) {
		this(role, List.of(content), null);
	}

	public Message(String role, ToolCall toolCall) {
		this(role, null, List.of(toolCall));
	}

	public Message(String role, String toolCallId, Content content) {
		this(role, content);
		this.toolCallId = toolCallId;
	}

	public String getRole() {
		return role;
	}

	public List<Content> getContent() {
		return content;
	}

	public List<ToolCall> getToolCalls() {
		return toolCalls;
	}

	public String getToolCallId() {
		return toolCallId;
	}

}