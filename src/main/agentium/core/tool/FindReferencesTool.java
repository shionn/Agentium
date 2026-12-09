package agentium.core.tool;

import java.util.ArrayList;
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
import org.eclipse.jdt.core.JavaModelException;
import org.eclipse.jdt.core.search.IJavaSearchConstants;
import org.eclipse.jdt.core.search.SearchEngine;
import org.eclipse.jdt.core.search.SearchMatch;
import org.eclipse.jdt.core.search.SearchParticipant;
import org.eclipse.jdt.core.search.SearchPattern;
import org.eclipse.jdt.core.search.SearchRequestor;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;

public class FindReferencesTool implements ITool {

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		IJavaProject project = retrieveProject(parameters);
		IType type = retrieveType(parameters, project);

		ArrayList<String> results = new ArrayList<String>();
		SearchPattern pattern = SearchPattern.createPattern(type, IJavaSearchConstants.REFERENCES);
		SearchEngine engine = new SearchEngine();
		engine
				.search(pattern, new SearchParticipant[] { SearchEngine.getDefaultSearchParticipant() },
						SearchEngine.createJavaSearchScope(new IJavaElement[] { project }), 
						new SearchRequestor() {
							@Override
							public void acceptSearchMatch(SearchMatch match) throws CoreException {
								results.add(match.getElement().toString());
							}
						}, new NullProgressMonitor());
		return results.toString();
	}

	private IJavaProject retrieveProject(Map<String, Object> parameters) {
		String projectName = readRequiredStringParam(parameters, "project");
		IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(projectName);
		if (project == null) {
			throw new IllegalStateException("project " + projectName + " not found");
		}
		return JavaCore.create(project);
	}

	private IType retrieveType(Map<String, Object> parameters, IJavaProject project) throws JavaModelException {
		String className = readRequiredStringParam(parameters, "class");
		IType type = project.findType(className);
		if (type == null) {
			throw new IllegalStateException("class " + className + " not found");
		}
		return type;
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
								.description(
										"Fully-qualified name of the Java class whose references to find. Ex: foo.bar.Qix")
								.build());
		parameters
				.put("project",
						Parameter
								.builder()
								.string()
								.description("Project that contains the class and where its references are searched.")
								.build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("project", "class");
	}

}
