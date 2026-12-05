package agentium.core.model;

import com.google.gson.annotations.SerializedName;

public class ToolExecutionRequest {

	@SerializedName("id")
	private String id;
	@SerializedName("name")
	private String name;
	@SerializedName("arguments")
	private String arguments;

	public ToolExecutionRequest(String id) {
		this.id = id;
		this.name = "";
		this.arguments = "";
	}

	public String getId() {
		return id;
	}

	public void setId(String id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getArguments() {
		return arguments;
	}

	public void setArguments(String arguments) {
		this.arguments = arguments;
	}

	public void append(String name, String arguments) {
		if (name != null) {
			this.name += name;
		}
		if (arguments != null) {
			this.arguments += arguments;
		}
	}

}
