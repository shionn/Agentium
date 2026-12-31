package agentium.core.session;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import com.google.gson.annotations.SerializedName;

import agentium.core.model.request.Content;
import agentium.core.model.request.Message;
import agentium.core.model.response.Response;

public class Session {

	@SerializedName("history")
	private List<Message> history = new ArrayList<Message>();
	@SerializedName("createDate")
	private Date createDate = new Date();
	@SerializedName("updateDate")
	private Date updateDate = new Date();
	@SerializedName("project")
	private String project;
	@SerializedName("title")
	private String title;

	public void addToHistory(List<Response> responses) {
		for (Response response : responses) {
			switch (response.getType()) {
			case FINISH:
				// Nothing to DO
				break;
			case CONTENT:
				history.add(new Message("assistant", Content.builder().text(response.getContent()).build()));
				break;
			case REASONING:
				// inutile CF agentium.core.model.response.builder.ResponseBuilder.onSse(Sse)
				// history.add(new Message("assistant",
				// Content.builder().text(response.getReasoningContent()).build()));
				break;
			case TOOL_CALL:
				history.add(new Message("assistant", response.getToolCall()));
				break;
			default:
				throw new IllegalArgumentException("Unexpected value: " + response.getType());
			}
		}
		this.updateDate = new Date();
	}

	public void addToolMessage(String toolCallId, String content) {
		this.history.add(new Message("tool", toolCallId, Content.builder().text(content).build()));
		this.updateDate = new Date();
	}

	public void add(Message message) {
		this.history.add(message);
		this.updateDate = new Date();
	}

	public String getDisplayName() {
		String description = title;
		if (description == null) {
			description = messages()
					.stream()
					.filter(m -> "user".equals(m.getRole()))
					.findFirst()
					.map(m -> m.getContent().getLast())
					.map(m -> m.getText().substring(0, Math.min(50, m.getText().length())))
					.orElse("UNAMED");
		}
		return new SimpleDateFormat("dd/MM HH:mm").format(updateDate) + " — " + description;
	}

	public List<Message> messages() {
		return this.history;
	}

	public Date getCreateDate() {
		return createDate;
	}

	public Date getUpdateDate() {
		return updateDate;
	}

	public void setProject(String project) {
		this.project = project;
	}

	public String getProject() {
		return project;
	}

	public String getTitle() {
		return title;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	@Override
	public int hashCode() {
		return createDate.hashCode();
	}

	public boolean equals(Object obj) {
		return hashCode() == obj.hashCode();
	}
}
