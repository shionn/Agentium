package agentium.core.tool;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceVisitor;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.text.StringMatcher;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.parameter.ParameterReader;

public class SearchFilesTool implements ITool {

	private static final String DESCRIPTION = "Find files by name in the workspace, recursively. Only * and ? wildcards are supported "
			+ "(no regex, no content search - use GrepFiles to search inside files).";
	private static final String PATH_DESCRIPTION = "workspace-relative path to search in. `/`=in all workspace, `/Project/`=in the project, `/Project/subfolder/`=in project subfolder";

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		StringMatcher query = new StringMatcher(
				new ParameterReader(Tool.SearchFiles, parameters).readRequiredValuedStringParam("query"),
				true, false);
		int limit = Math.clamp(new ParameterReader(Tool.SearchFiles, parameters).readIntParam("limit", 100), 1, 500);
		IResource folder = new ParameterReader(Tool.SearchFiles, parameters).readRessourcePath("path");

		List<String> results = new ArrayList<>();
		folder.accept(new IResourceVisitor() {
			@Override
			public boolean visit(IResource resource) throws CoreException {
				if (resource.isDerived()) {
					return false;
				}
				if (resource.getType() == IResource.FILE) {
					IPath path = resource.getFullPath();
					String pathName = path.toString();
					String filename = resource.getName();
					if (query.match(filename) && results.size() < limit) {
						results.add(pathName);
					}
				}
				return results.size() < limit;
			}
		});
		return results.toString();
	}

	@Override
	public String getDescription() {
		return DESCRIPTION;
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<>();
		parameters
				.put("query",
						Parameter
								.builder()
								.string()
								.description("file name query - only *, ? wildcard is supported.")
								.build());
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
		return Arrays.asList("query", "path");
	}

}
