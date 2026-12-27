package agentium.core.tool;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IResource;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.marker.MarkerReader;
import agentium.core.tool.parameter.ParameterReader;

public class ReadProjectProblemsTool implements ITool {
	private static final String DESCRIPTION = "Read build problems (errors, warnings, infos) reported by Eclipse "
			+ "markers. Use it to self-check a project or file after editing code. "
			+ "Reflects the state of the last build.";

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		IResource resource = new ParameterReader(parameters).readRessourcePath("path");
		int limit = Math.clamp(new ParameterReader(parameters).readIntParam("limit", 100), 1, 500);
		List<IMarker> problems = new MarkerReader().findProblems(resource);
		return buildResponse(resource, limit, problems);
	}

	private String buildResponse(IResource resource, int limit, List<IMarker> problems) {
		StringBuilder response = new StringBuilder();
		problems.stream().limit(limit).forEach(marker -> {
			response
					.append('[')
					.append(mapSeverity(marker))
					.append("] ")
					.append(marker.getResource().getFullPath().toString())
					.append(':');
			int line = marker.getAttribute(IMarker.LINE_NUMBER, -1);
			if (line != -1) {
				response.append(line);
			}
			response.append(" - ").append(marker.getAttribute(IMarker.MESSAGE, "unknown problem")).append('\n');
		});
		if (limit < problems.size()) {
			response.append(problems.size() - limit).append(" more problems not shown");
		}
		return response.toString();
	}

	private String mapSeverity(IMarker marker) {
		int severity = marker.getAttribute(IMarker.SEVERITY, IMarker.SEVERITY_ERROR);
		return switch (severity) {
		case IMarker.SEVERITY_ERROR -> "ERROR";
		case IMarker.SEVERITY_WARNING -> "WARNING";
		case IMarker.SEVERITY_INFO -> "INFO";
		default -> "UNKNOWN";
		};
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
