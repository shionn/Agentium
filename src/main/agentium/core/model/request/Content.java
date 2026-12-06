package agentium.core.model.request;

import com.google.gson.annotations.SerializedName;

public abstract class Content {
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

	public abstract void append(String value);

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

		@Override
		public void append(String value) {
			this.text += value;
		}
	}

}