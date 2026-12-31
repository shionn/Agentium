package agentium.core.tool;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.jdt.core.IJavaElement;
import org.eclipse.jdt.core.IJavaProject;
import org.eclipse.jdt.core.search.IJavaSearchConstants;
import org.eclipse.jdt.core.search.SearchEngine;
import org.eclipse.jdt.core.search.SearchMatch;
import org.eclipse.jdt.core.search.SearchParticipant;
import org.eclipse.jdt.core.search.SearchPattern;
import org.eclipse.jdt.core.search.SearchRequestor;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.parameter.ParameterReader;

public class FindReferencesTool implements ITool {

	private static final String PROJECT_DESCRIPTION = "name of the project that contains the class.";
	private static final String TARGET_DESCRIPTION = "fully-qualified class or method whose references to find. "
			+ "`com.example.Foo` for all usages, or `com.example.Foo#bar(java.lang.String)` for one method.";
	private static final String DESCRIPTION = "Find the Java code elements that reference a given class or method, across the workspace. "
			+ "Java symbols only - for text search (strings, config, non-Java files) use GrepFiles.";

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		IJavaProject project = new ParameterReader(Tool.FindReferences, parameters).retrieveProject();
		IJavaElement target = new ParameterReader(Tool.FindReferences, parameters).retrieveTarget(project);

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

	@Override
	public String getDescription() {
		return DESCRIPTION;
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<String, Parameter>();
		parameters.put("target", Parameter.builder().string().description(TARGET_DESCRIPTION).build());
		parameters.put("project", Parameter.builder().string().description(PROJECT_DESCRIPTION).build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("target", "project");
	}

}
