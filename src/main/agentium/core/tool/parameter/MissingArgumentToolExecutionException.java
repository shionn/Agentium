package agentium.core.tool.parameter;

import java.util.Map;

import agentium.core.tool.Tool;
import agentium.core.tool.ToolExecutionException;

public class MissingArgumentToolExecutionException extends ToolExecutionException {
	private static final long serialVersionUID = 6066641576267012553L;

	public MissingArgumentToolExecutionException(String parameter, Tool tool, Map<String, Object> parameters) {
		super(buildMessage(parameter, tool, parameters));
	}

	private static String buildMessage(String parameter, Tool tool, Map<String, Object> parameters) {
		return new StringBuilder()
				.append("Tool '")
				.append(tool.getName())
				.append("' call rejected: missing required parameter `")
				.append(parameter)
				.append("`.")
				.append(" Expected parameters: ")
				.append(requireds(tool))
				.append('.')
				.append(" Received keys: ")
				.append(received(parameters))
				.append('.')
				.append(" Re-issue the tool call with the exact expected parameter names.")
				.toString();
	}


}
