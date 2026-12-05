package agentium.core.model;

import com.google.gson.annotations.SerializedName;

/** OpenAI tool wrapper — type + function metadata. */
public class Tool {
	@SerializedName("type")
	private String type;

	@SerializedName("function")
	private Function function;

	public Tool(String type, Function function) {
		this.type = type;
		this.function = function;
	}

	public String getType() {
		return type;
	}

	public void setType(String type) {
		this.type = type;
	}

	public Function getFunction() {
		return function;
	}

	public void setFunction(Function f) {
		this.function = f;
	}

	/** OpenAI tool "function" metadata. */
	public static class Function {
		@SerializedName("name")
		private String name;

		@SerializedName("description")
		private String description;

		@SerializedName("parameters")
		private Object parameters;

		public Function(String name, String description, Object parameters) {
			this.name = name;
			this.description = description;
			this.parameters = parameters;
		}

		public Function() {
		}

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
		}

		public String getDescription() {
			return description;
		}

		public void setDescription(String description) {
			this.description = description;
		}

		public Object getParameters() {
			return parameters;
		}

		public void setParameters(Object parameters) {
			this.parameters = parameters;
		}
	}
}