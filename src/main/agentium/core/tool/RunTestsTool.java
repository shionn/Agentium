package agentium.core.tool;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.jdt.core.IJavaProject;
import org.eclipse.jdt.core.IType;

import agentium.core.mode.Mode;
import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.parameter.ParameterReader;
import agentium.core.tool.test.TestResultFormatter;
import agentium.core.tool.test.TestResults;
import agentium.core.tool.test.TestRunner;

public class RunTestsTool implements ITool {
	private static final String DESCRIPTION = "Run the JUnit tests of the project and report the results. Use after code edits or "
			+ "before finishing a task to verify that the tests still pass. The response contains a "
			+ "summary (number of tests run, failures, skipped) followed by each failure with its " + "stack trace.";
	private static final String PROJECT_DESCRIPTION = "name of the project to run tests in  (ex: `Agentium`)";
	private static final String TEST_CLASS_DESCRIPTION = "fully qualified name of the test class to run "
			+ "(ex: `agentium.core.client.stream.SseParserTest`). When omitted, all tests of the project are run";

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		IJavaProject project = new ParameterReader(Tool.RunTests, parameters).retrieveProject();
		IType testClass = new ParameterReader(Tool.RunTests, parameters).retrieveTestClass(project);
		TestResults testResults = new TestRunner().run(project, testClass);
		return new TestResultFormatter().format(project, testResults);
	}

	@Override
	public String getDescription() {
		return DESCRIPTION;
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<>();
		parameters.put("project", Parameter.builder().string().description(PROJECT_DESCRIPTION).build());
		parameters.put("testClass", Parameter.builder().string().description(TEST_CLASS_DESCRIPTION).build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("project");
	}

	@Override
	public List<Mode> getModes() {
		return Arrays.asList(Mode.Agent, Mode.Ask, Mode.Conductor);
	}

}
