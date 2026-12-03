package agentium.views;

public class ChatBrowserMessage {

	private String type;
	private String theme;
	private String delta;
	private String message;

	public ChatBrowserMessage(String type) {
		this.type = type;
	}

	public String getType() {
		return type;
	}

	public ChatBrowserMessage theme(String theme) {
		this.theme = theme;
		return this;
	}

	public String getTheme() {
		return theme;
	}

	public ChatBrowserMessage delta(String delta) {
		this.delta = delta;
		return this;
	}

	public String getDelta() {
		return delta;
	}

	public ChatBrowserMessage message(String message) {
		this.message = message;
		return this;
	}

	public String getMessage() {
		return message;
	}
}
