package agentium.core.tool;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IResource;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.marker.MarkerFormatter;
import agentium.core.tool.marker.MarkerReader;
import agentium.core.tool.parameter.ParameterReader;

public class ReadProjectProblemsTool implements ITool {
	private static final String DESCRIPTION = "Read build problems (errors, warnings, infos) reported by Eclipse "
			+ "markers. Use it to self-check a project or file after editing code. "
			+ "Reflects the state of the last build.";
	private static final String PATH_DESCRIPTION = "workspace-relative path to search in. `/`=in all workspace, `/Project/`=in the project, `/Project/subfolder/`=in project subfolder";

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		IResource resource = new ParameterReader(Tool.ReadProjectProblems, parameters).readRessourcePath("path");
		int limit = Math
				.clamp(new ParameterReader(Tool.ReadProjectProblems, parameters).readIntParam("limit", 100), 1, 500);
		List<IMarker> problems = new MarkerReader().findProblems(resource);
		return new MarkerFormatter().format(problems, limit);
	}

	@Override
	public String getDescription() {
		return DESCRIPTION;
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<String, Parameter>();
		parameters.put("path", Parameter.builder().string().description(PATH_DESCRIPTION).build());
		parameters
				.put("limit",
						Parameter
								.builder()
								.integer()
								.description("max results to return. Default 100, max 500.")
								.build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("path");
	}

}
