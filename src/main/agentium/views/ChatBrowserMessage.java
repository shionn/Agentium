package agentium.views;

public class ChatBrowserMessage {

	private String type;
	private String theme;

	public ChatBrowserMessage(String type) {
		this.type = type;
	}

	public ChatBrowserMessage theme(String theme) {
		this.theme = theme;
		return this;
	}

	public String getType() {
		return type;
	}

	public String getTheme() {
		return theme;
	}

}
