package agentium.core.tool.test;

import java.util.List;

import org.eclipse.jdt.junit.model.ITestCaseElement;

public record TestResults(int testCount, List<ITestCaseElement> failures, List<ITestCaseElement> skippeds) {

}
