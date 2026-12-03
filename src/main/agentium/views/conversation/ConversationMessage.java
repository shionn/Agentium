package agentium.views.conversation;

public class ConversationMessage {

	private String type;
	private String theme;
	private String delta;
	private String message;

	public ConversationMessage(String type) {
		this.type = type;
	}

	public String getType() {
		return type;
	}

	public ConversationMessage theme(String theme) {
		this.theme = theme;
		return this;
	}

	public String getTheme() {
		return theme;
	}

	public ConversationMessage delta(String delta) {
		this.delta = delta;
		return this;
	}

	public String getDelta() {
		return delta;
	}

	public ConversationMessage message(String message) {
		this.message = message;
		return this;
	}

	public String getMessage() {
		return message;
	}
}
