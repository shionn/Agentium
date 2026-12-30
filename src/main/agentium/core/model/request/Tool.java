package agentium.core.model.request;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
		private Parameters parameters;

		public Function(String name, String description, Parameters parameters) {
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

		public Parameters getParameters() {
			return parameters;
		}

		public void setParameters(Parameters parameters) {
			this.parameters = parameters;
		}

		public static class Parameters {
			@SerializedName("type")
			private String type;

			@SerializedName("properties")
			private Map<String, Parameter> properties;

			@SerializedName("required")
			private List<String> required;

			public Parameters(Map<String, Parameter> properties, List<String> required) {
				this.type = "object";
				this.properties = properties;
				this.required = required;
			}

			public Parameters(Map<String, Parameter> properties) {
				this.type = "object";
				this.properties = properties;
				this.required = new ArrayList<String>(properties.keySet());
			}

			public static class Parameter {
				@SerializedName("type")
				private String type;
				@SerializedName("description")
				private String description;
				@SerializedName("pattern")
				private String pattern;
				@SerializedName("items")
				public Parameter items;
				@SerializedName("required")
				public String[] required;
				@SerializedName("properties")
				private Map<String, Parameter> properties;

				public static Builder builder() {
					return new Builder();
				}

				public void setType(String type) {
					this.type = type;
				}

				public String getType() {
					return type;
				}

				public void setDescription(String description) {
					this.description = description;
				}

				public String getDescription() {
					return description;
				}

				public void setPattern(String pattern) {
					this.pattern = pattern;
				}

				public String getPattern() {
					return pattern;
				}

				public Map<String, Parameter> getProperties() {
					return properties;
				}

				public String[] getRequired() {
					return required;
				}

				public Parameter getItems() {
					return items;
				}

				public static class Builder {
					private Parameter parameter = new Parameter();

					public Builder type(String type) {
						parameter.type = type;
						return this;
					}

					public Builder string() {
						return type("string");
					}

					public Builder integer() {
						return type("integer");
					}

					public Builder array() {
						return type("array");
					}

					public Builder object() {
						return type("object");
					}

					public Builder description(String description) {
						parameter.description = description;
						return this;
					}

					public Builder pattern(String pattern) {
						parameter.pattern = pattern;
						return this;
					}

					public Builder items(Parameter items) {
						parameter.items = items;
						return this;
					}

					public Builder required(String... required) {
						parameter.required = required;
						return this;
					}

					public Builder properties(String name, Parameter parameter) {
						if (parameter.properties == null) {
							parameter.properties = new HashMap<>();
						}
						parameter.properties.put(name, parameter);
						return this;
					}

					public Parameter build() {
						return parameter;
					}

				}

			}

		}

	}
}