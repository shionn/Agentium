package agentium.views.conversation;

public class ConversationMessage {

	private String type;
	private String message;
	private boolean forceNew;

	public ConversationMessage(String type) {
		this.type = type;
	}

	public String getType() {
		return type;
	}

	public ConversationMessage message(String message) {
		this.message = message;
		return this;
	}

	public String getMessage() {
		return message;
	}

	public ConversationMessage forceNew(boolean forceNew) {
		this.forceNew = forceNew;
		return this;
	}

	public boolean isForceNew() {
		return forceNew;
	}

}
