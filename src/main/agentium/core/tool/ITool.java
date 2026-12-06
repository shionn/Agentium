package agentium.core.tool;

import java.util.List;
import java.util.Map;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.model.response.sse.Sse.Choice.Delta.ToolCall;

public interface ITool {

	String doTooling(ToolCall call) throws Exception;

	String getName();

	String getDescription();

	Map<String, Parameter> getParameters();

	List<String> getRequiredParameters();


}
