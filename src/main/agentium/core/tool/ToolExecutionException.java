package agentium.core.tool;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;

public class ToolExecutionException extends RuntimeException {
private static final long serialVersionUID = 2772067422844773282L;

	public ToolExecutionException(String message) {
		super(message);
	}

	protected static String requireds(Tool tool) {
		List<String> parameters = new ArrayList<>();
		for (String name : tool.getRequiredParameters()) {
			Parameter parameter = tool.getParameters().get(name);
			parameters.add(name + requireds(parameter));
		}
		return "{" + String.join(", ", parameters) + "}";
	}

	private static String requireds(Parameter parameter) {
		if ("array".equals(parameter.getType())) {
			return "[" + requireds(parameter.getItems()) + "]";
		}
		if ("object".equals(parameter.getType())) {
			List<String> result = new ArrayList<>();
			for (String name : parameter.getRequired()) {
				result.add(name + requireds(parameter.getProperties().get(name)));
			}
			return "{" + String.join(", ", result) + "}";
		}
		return "";
	}

	@SuppressWarnings("unchecked")
	protected static String received(Object object) {
		if (object instanceof Map map) {
			List<String> result = new ArrayList<>();
			for (Entry<String, Object> e : ((Map<String, Object>) map).entrySet()) {
				result.add(e.getKey() + received(e.getValue()));
			}
			return "{" + String.join(", ", result) + "}";
		} else if (object instanceof List list) {
			List<String> result = new ArrayList<>();
			for (Object o : list) {
				result.add(received(o));
			}
			return result.toString();
		}
		return "";
	}

}
