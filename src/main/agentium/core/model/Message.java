package agentium.core.model;

import java.util.List;

import com.google.gson.annotations.SerializedName;

/** Message rôle/content pour l'endpoint. */
public class Message {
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