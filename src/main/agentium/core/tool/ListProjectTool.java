package agentium.core.tool;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;

public class ListProjectTool implements ITool {

	private static final String DESCRIPTION = "List all projects in the workspace. Use it to discover project names, "
			+ "which are required by tools taking a `project` parameter (BuildProject, RunTests, FindReferences).";

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
		return Arrays.stream(root.getProjects()).map(IProject::getName).toList().toString();
	}

	@Override
	public String getDescription() {
		return DESCRIPTION;
	}

	@Override
	public Map<String, Parameter> getParameters() {
		return new HashMap<String, Parameter>();
	}

	@Override
	public List<String> getRequiredParameters() {
		return new ArrayList<String>();
	}

}
