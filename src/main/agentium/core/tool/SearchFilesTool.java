package agentium.core.tool;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceVisitor;
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.text.StringMatcher;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;

public class SearchFilesTool implements ITool {

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		String projectName = (String) parameters.get("project");
		StringMatcher query = new StringMatcher((String) parameters.get("query"), true, false);
		int limit = (int) parameters.get("limit");
		IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
		IProject project = root.getProject(projectName);
		List<String> results = new ArrayList<>();
		project.accept(new IResourceVisitor() {
			@Override
			public boolean visit(IResource resource) throws CoreException {
				if (resource.isDerived()) {
					return false;
				}
				if (resource.getType() == IResource.FILE) {
					IPath path = resource.getFullPath();
					String pathName = path.toString();
					if (query.match(pathName) && results.size() < limit) {
						results.add(pathName);
					}
				}
				return true;
			}
		});
		return results.toString();
	}

	@Override
	public String getDescription() {
		return "Find any files  by name in project (*, ? wildcard supported). Default file-path finder.";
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
		parameters.put("project", Parameter.builder().string().build());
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
		return Arrays.asList("query", "project");
	}

}
