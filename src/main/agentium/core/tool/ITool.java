package agentium.core.tool;

import java.util.List;
import java.util.Map;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;

public interface ITool {
	String getName();

	String getDescription();

	Map<String, Parameter> getParameters();

	List<String> getRequiredParameters();
}
