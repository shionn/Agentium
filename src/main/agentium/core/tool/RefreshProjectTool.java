package agentium.core.tool;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.jdt.core.IJavaProject;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.parameter.ParameterReader;

public class RefreshProjectTool implements ITool {
	private static final String DESCRIPTION = "Refresh a project to resynchronize the Eclipse workspace cache with the file system. Use after external changes (git pull, external editor, CLI).";
	private static final String PROJECT_DESCRIPTION = "name of the project to refresh (ex: `Agentium`)";

	@Override
	public String doTooling(Map<String, Object> parameters) {
		IJavaProject project = new ParameterReader(Tool.RefreshProject, parameters).retrieveProject();
		try {
			project.getProject().refreshLocal(IResource.DEPTH_INFINITE, new NullProgressMonitor());
		} catch (CoreException e) {
			throw new ToolExecutionException("Refresh failed: " + e.getMessage());
		}
		return "Project [" + project.getElementName() + "] refreshed.";
	}

	@Override
	public String getDescription() {
		return DESCRIPTION;
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<>();
		parameters.put("project", Parameter.builder().string().description(PROJECT_DESCRIPTION).build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("project");
	}

}
