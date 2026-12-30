package agentium.core.tool;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IncrementalProjectBuilder;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.jdt.core.IJavaProject;

import agentium.core.mode.Mode;
import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.marker.MarkerFormatter;
import agentium.core.tool.marker.MarkerReader;
import agentium.core.tool.parameter.ParameterReader;

public class BuildProjectTool implements ITool {
	private static final String DESCRIPTION = "Compile the project with the Eclipse builder and report the resulting "
			+ "build problems. Use after code edits to guarantee fresh markers for ReadProjectProblems.";
	private static final String PROJECT_DESCRIPTION = "name of the project to build (ex: `Agentium`)";

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		IJavaProject project = new ParameterReader(Tool.BuildProject, parameters).retrieveProject();
		project.getProject().build(IncrementalProjectBuilder.INCREMENTAL_BUILD, new NullProgressMonitor());
		List<IMarker> problems = new MarkerReader().findProblems(project.getProject());
		long errors = problems
				.stream()
				.filter(m -> m.getAttribute(IMarker.SEVERITY, 0) == IMarker.SEVERITY_ERROR)
				.count();
		return "Build of project '" + project.getProject().getName() + "' finished with " + errors + " error(s).\n"
				+ new MarkerFormatter().format(problems, 100);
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

	@Override
	public List<Mode> getModes() {
		return Arrays.asList(Mode.Agent);
	}
}
