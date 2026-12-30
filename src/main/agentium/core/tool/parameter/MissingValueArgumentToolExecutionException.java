package agentium.core.tool.parameter;

import java.util.Map;

import agentium.core.tool.Tool;
import agentium.core.tool.ToolExecutionException;

public class MissingValueArgumentToolExecutionException extends ToolExecutionException {
	private static final long serialVersionUID = -8592869000725144945L;

	public MissingValueArgumentToolExecutionException(String parameter, Tool tool, Map<String, Object> parameters) {
		super(buildMessage(parameter, tool, parameters));
	}

	private static String buildMessage(String parameter, Tool tool, Map<String, Object> parameters) {
		return new StringBuilder()
				.append("Tool '")
				.append(tool.getName())
				.append("' call rejected: parameter `")
				.append(parameter)
				.append("` is present but empty.")
				.append(" Expected parameters: ")
				.append(requireds(tool))
				.append('.')
				.append(" Received keys: ")
				.append(received(parameters))
				.append('.')
				.append(" Provide a non-empty value for `")
				.append(parameter)
				.append("`, or omit it if optional.")
				.toString();
	}

}
