package agentium.core.tool.test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.ILaunchConfiguration;
import org.eclipse.debug.core.ILaunchConfigurationType;
import org.eclipse.debug.core.ILaunchConfigurationWorkingCopy;
import org.eclipse.debug.core.ILaunchManager;
import org.eclipse.jdt.core.IClasspathEntry;
import org.eclipse.jdt.core.IJavaProject;
import org.eclipse.jdt.core.IType;
import org.eclipse.jdt.core.JavaModelException;
import org.eclipse.jdt.junit.JUnitCore;
import org.eclipse.jdt.junit.TestRunListener;
import org.eclipse.jdt.junit.model.ITestCaseElement;
import org.eclipse.jdt.junit.model.ITestElement.Result;
import org.eclipse.jdt.junit.model.ITestRunSession;
import org.eclipse.jdt.launching.IJavaLaunchConfigurationConstants;

import agentium.core.tool.ToolExecutionException;

public class TestRunner extends TestRunListener {
	// PDE pour plus tard si jamais org.eclipse.pde.ui.JunitLaunchConfig
	private static final String LAUNCH_TYPE = "org.eclipse.jdt.junit.launchconfig";

	private int testCount = 0;
	private List<ITestCaseElement> failures = new ArrayList<>();
	private List<ITestCaseElement> skippeds = new ArrayList<>();
	private CountDownLatch latch = new CountDownLatch(1);

	public TestResults run(IJavaProject project, IType testClazz) throws CoreException, InterruptedException {
		reset();
		ILaunchManager manager = DebugPlugin.getDefault().getLaunchManager();
		ILaunchConfigurationType type = manager.getLaunchConfigurationType(LAUNCH_TYPE);

		ILaunchConfiguration configuration = retreiveLaunchConfiguration(project, testClazz, manager, type);
		JUnitCore.addTestRunListener(this);
		try {
			configuration.launch(ILaunchManager.RUN_MODE, new NullProgressMonitor());
			latch.await();
		} finally {
			JUnitCore.removeTestRunListener(this);
			configuration.delete();
		}
		return new TestResults(testCount, failures, skippeds);
	}

	private void reset() {
		testCount = 0;
		failures.clear();
		skippeds.clear();
		latch = new CountDownLatch(1);
	}

	@Override
	public void testCaseFinished(ITestCaseElement testCase) {
		testCount++;
		Result result = testCase.getTestResult(false);
		if (result == Result.ERROR || result == Result.FAILURE) {
			failures.add(testCase);
		} else if (result == Result.IGNORED) {
			skippeds.add(testCase);
		}
	}

	@Override
	public void sessionFinished(ITestRunSession session) {
		latch.countDown();
	}

	private ILaunchConfiguration retreiveLaunchConfiguration(IJavaProject project, IType testClazz,
			ILaunchManager manager, ILaunchConfigurationType type) throws CoreException {
		String configName = manager.generateLaunchConfigurationName(project.getElementName() + " Run All Test");
		ILaunchConfigurationWorkingCopy configuration = type.newInstance(null, configName);
		configuration.setAttribute(IJavaLaunchConfigurationConstants.ATTR_PROJECT_NAME, project.getElementName());
		configuration.setAttribute("org.eclipse.jdt.junit.TEST_KIND", retreiveJUnitVersion(project));
		if (testClazz == null) {
			configuration.setAttribute("org.eclipse.jdt.junit.CONTAINER", "=" + project.getElementName());
		} else {
			configuration
					.setAttribute(IJavaLaunchConfigurationConstants.ATTR_MAIN_TYPE_NAME,
							testClazz.getFullyQualifiedName());
		}
		return configuration;
	}

	private static final Pattern JUNIT_JAR_VERSION = Pattern.compile("junit-jupiter-api[-_](\\d+)\\.(\\d+)");

	private String retreiveJUnitVersion(IJavaProject project) throws JavaModelException {
		IClasspathEntry[] entries = project.getResolvedClasspath(true);
		for (IClasspathEntry entry : entries) {
			// TODO peut etre getEntryKind() == IClasspathEntry.CPE_CONTAINER
			IPath path = entry.getPath();
			if (path != null) {
				String segment = path.lastSegment();
				if (segment == null) {
					segment = path.toString();
				}
				Matcher matcher = JUNIT_JAR_VERSION.matcher(segment);
				if (matcher.find()) {
					int major = Integer.parseInt(matcher.group(1));
					if (major == 5) {
						return "org.eclipse.jdt.junit.loader.junit5";
					} else if (major == 6) {
						return "org.eclipse.jdt.junit.loader.junit6";
					} else {
						throw new ToolExecutionException("Agentium does not support junit-jupiter-api " + major);
					}
				}
			}
		}
		if (project.findType("org.junit.jupiter.api.Test") != null) {
			return "org.eclipse.jdt.junit.loader.junit6";
		}
		if (project.findType("org.junit.Test") != null) {
			return "org.eclipse.jdt.junit.loader.junit4";
		}
		if (project.findType("junit.framework.TestCase") != null) {
			return "org.eclipse.jdt.junit.loader.junit3";
		}
		throw new ToolExecutionException("Agentium does not found junit version");
	}

}
