package agentium.core.tool.test;

import java.util.Arrays;

import org.eclipse.jdt.core.IJavaProject;

public class TestResultFormatter {

	private static final int MAX = 50;

	public String format(IJavaProject project, TestResults testResults) {
		StringBuilder response = new StringBuilder();
		if (testResults.testCount() == 0) {
			response.append("No tests found in project '").append(project.getElementName()).append("'.");
		} else {
			response
					.append("Tests of project '")
					.append(project.getElementName())
					.append("' finished: ")
					.append(testResults.testCount())
					.append(" run, ")
					.append(testResults.failures().size())
					.append(" failure(s), ")
					.append(testResults.skippeds().size())
					.append(" skipped.")
					.append('\n');
			testResults.failures().stream().limit(MAX).forEach(testCase -> {
				response
						.append("[FAIL] ")
						.append(testCase.getTestClassName())
						.append('#')
						.append(testCase.getTestMethodName())
						.append('\n');
				if (testCase.getFailureTrace() != null) {
					String trace = testCase.getFailureTrace().getTrace();
					Arrays.stream(trace.split("\n")).limit(10).forEach(line -> response.append(line).append('\n'));
				}
			});
			if (testResults.failures().size() > MAX) {
				response.append(testResults.failures().size() - MAX).append(" more failures not shown.");
			}
		}
		return response.toString();
	}

}
