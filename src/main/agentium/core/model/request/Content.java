package agentium.core.model.request;

import com.google.gson.annotations.SerializedName;

public class Content {

	@SerializedName("type")
	private String type;
	@SerializedName("text")
	private String text;

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}


	public void setText(String text) {
		this.text = text;
	}

	public String getText() {
		return text;
	}

	public static Builder builder() {
		return new Builder();
	}

	public static class Builder {
		private Content content = new Content();

		public Builder text(String text) {
			content.type="text";
			content.text = text;
			return this;
		}

		public Content build() {
			return content;
		}

	}

}