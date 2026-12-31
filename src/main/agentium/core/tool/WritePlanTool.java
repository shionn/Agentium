package agentium.core.tool;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;

import agentium.core.mode.Mode;
import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.file.FileWriter;
import agentium.core.tool.parameter.ParameterReader;

public class WritePlanTool implements ITool {

	private static final String DESCRIPTION = "Saves the current plan as a markdown artifact in the workspace plans folder (/<project>/plans/<plan-name>.md). "
			+ "The storage location is derived from the plan name, the caller only provides the name and the content. "
			+ "Calling it again with the same name overwrites the artifact — use it to save the plan and to re-save it after each feedback round.";
	private static final String CONTENT_DESCRIPTION = "Full markdown content of the plan, respecting the plan style guide.";
	private static final String NAME_PARAMETER = "Plan name, used as the artifact file name (ex: \"Refactor Chat Service\" → /<project>/plans/refactor-chat-service.md)";

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		IFile file = new ParameterReader(Tool.WritePlan, parameters).readPlanPath();
		String content = new ParameterReader(Tool.WritePlan, parameters).readRequiredValuedStringParam("content");
		new FileWriter().write(file, content);
		return "Plan " + file.getFullPath().toString() + " written.";
	}

	@Override
	public String getDescription() {
		return DESCRIPTION;
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<String, Parameter>();
		parameters.put("name", Parameter.builder().string().description(NAME_PARAMETER).build());
		parameters.put("content", Parameter.builder().string().description(CONTENT_DESCRIPTION).build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("name", "content");
	}

	@Override
	public List<Mode> getModes() {
		return Arrays.asList(Mode.Plan);
	}

}
