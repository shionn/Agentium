package agentium.core.model;

import java.util.List;

import com.google.gson.annotations.SerializedName;

/** Message rôle/content pour l'endpoint. */
public class Message {
	@SerializedName("role")
	private String role;
	@SerializedName("content")
	private List<Content> content;
	@SerializedName("tool_execution_requests")
	private List<ToolExecutionRequest> toolExecutionRequests;

	public Message(String role, List<Content> content, List<ToolExecutionRequest> toolExecutionRequests) {
		this.role = role;
		this.content = content;
		this.toolExecutionRequests = toolExecutionRequests;
	}

	public Message(String role, Content content) {
		this(role, List.of(content), null);
	}

	public Message(String role, ToolExecutionRequest toolExecutionRequests) {
		this(role, null, List.of(toolExecutionRequests));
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

	public List<ToolExecutionRequest> getToolExecutionRequests() {
		return toolExecutionRequests;
	}

}