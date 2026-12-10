package agentium.core.tool;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.jdt.core.IJavaElement;
import org.eclipse.jdt.core.IJavaProject;
import org.eclipse.jdt.core.JavaModelException;
import org.eclipse.jdt.core.search.IJavaSearchConstants;
import org.eclipse.jdt.core.search.SearchEngine;
import org.eclipse.jdt.core.search.SearchMatch;
import org.eclipse.jdt.core.search.SearchParticipant;
import org.eclipse.jdt.core.search.SearchPattern;
import org.eclipse.jdt.core.search.SearchRequestor;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.jdt.JdtFinder;

public class FindReferencesTool implements ITool {

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		IJavaProject project = retrieveProject(parameters);
		IJavaElement target = retrieveTarget(parameters, project);

		ArrayList<String> results = new ArrayList<String>();
		SearchPattern pattern = SearchPattern.createPattern(target, IJavaSearchConstants.ALL_OCCURRENCES);
		SearchEngine engine = new SearchEngine();
		engine
				.search(pattern, new SearchParticipant[] { SearchEngine.getDefaultSearchParticipant() },
						SearchEngine.createWorkspaceScope(), 
						new SearchRequestor() {
							@Override
							public void acceptSearchMatch(SearchMatch match) {
								results.add(match.getElement().toString());
							}
						}, new NullProgressMonitor());
		return results.toString();
	}

	private IJavaProject retrieveProject(Map<String, Object> parameters) {
		String projectName = readRequiredStringParam(parameters, "project");
		return new JdtFinder().findProject(projectName);
	}

//	private IType retrieveType(Map<String, Object> parameters, IJavaProject project) throws JavaModelException {
//		String className = readRequiredStringParam(parameters, "class");
//		return new JdtFinder().retreiveType(project, className);
//	}

	private IJavaElement retrieveTarget(Map<String, Object> parameters, IJavaProject project)
			throws JavaModelException {
		String targetRef = readRequiredStringParam(parameters, "target");
		if (targetRef.contains("#")) {
			return new JdtFinder().retreiveMethod(project, targetRef);
		}
		return new JdtFinder().retreiveType(project, targetRef);
	}

	@Override
	public String getDescription() {
		return "Find every file and line that uses a given class or method.";
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<String, Parameter>();
//		parameters
//				.put("class",
//						Parameter
//								.builder()
//								.string()
//								.description(
//										"Fully-qualified name of the Java class whose references to find. Ex: foo.bar.Qix")
//								.build());
		parameters
				.put("target", Parameter
						.builder()
						.string()
						.description(
								"Fully-qualified class or method whose references to find. "
										+ "'com.example.Foo' for all usages, or 'com.example.Foo#bar(java.lang.String)' for one method.")
						.build());
		parameters
				.put("project",
						Parameter
								.builder()
								.string()
								.description("Name of the project that contains the class.")
								.build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("class", "project");
	}

}
