package agentium.core.tool;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.jdt.core.IJavaElement;
import org.eclipse.jdt.core.IJavaProject;
import org.eclipse.jdt.core.IType;
import org.eclipse.jdt.core.JavaCore;
import org.eclipse.jdt.core.search.IJavaSearchConstants;
import org.eclipse.jdt.core.search.SearchEngine;
import org.eclipse.jdt.core.search.SearchMatch;
import org.eclipse.jdt.core.search.SearchParticipant;
import org.eclipse.jdt.core.search.SearchPattern;
import org.eclipse.jdt.core.search.SearchRequestor;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;

public class FindReferenceTool implements ITool {

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		IJavaProject project = retreiveProject(parameters);
		String className = readRequiredStringParam(parameters, "class");
		IType type = project.findType(className);
		if (type == null) {
			throw new IllegalStateException("class " + className + " not found");
		}

		SearchPattern pattern = SearchPattern.createPattern(type, IJavaSearchConstants.REFERENCES);
		SearchEngine engine = new SearchEngine();
		engine
				.search(pattern, new SearchParticipant[] { SearchEngine.getDefaultSearchParticipant() },
						SearchEngine.createJavaSearchScope(new IJavaElement[] { project }), new SearchRequestor() {

							@Override
							public void acceptSearchMatch(SearchMatch match) throws CoreException {
								System.out.println(match);
							}
						}, new NullProgressMonitor());
		return null;
	}

	private IJavaProject retreiveProject(Map<String, Object> parameters) {
		String projectName = readRequiredStringParam(parameters, "project");
		IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(projectName);
		if (project == null) {
			throw new IllegalStateException("project " + projectName + " not found");
		}
		return JavaCore.create(project);
	}

	@Override
	public String getDescription() {
		return "Find all references/usages of a Java class across the project.";
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<String, Parameter>();
		parameters
				.put("class",
						Parameter
								.builder()
								.string()
								.description("Fully qualified class name. Ex: foo.bar.Qix")
								.build());
		parameters.put("project", Parameter.builder().string().description("project to search in").build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("project", "class");
	}

}
