package agentium.core.tool.parameter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.Path;
import org.eclipse.jdt.core.IJavaElement;
import org.eclipse.jdt.core.IJavaProject;
import org.eclipse.jdt.core.IType;
import org.eclipse.jdt.core.JavaModelException;

import agentium.core.context.Context;
import agentium.core.tool.Tool;
import agentium.core.tool.ToolExecutionException;
import agentium.core.tool.jdt.JdtFinder;

public class ParameterReader {

	private Tool tool;
	private Map<String, Object> parameters;
	private Map<String, Object> rootParameters;

	public ParameterReader(Tool tool, Map<String, Object> parameters) {
		this(tool, parameters, parameters);
	}

	private ParameterReader(Tool tool, Map<String, Object> parameters, Map<String, Object> rootParameters) {
		this.tool = tool;
		this.parameters = parameters;
		this.rootParameters = rootParameters;
	}

	public IJavaProject retrieveProject() {
		String projectName = readRequiredValuedStringParam("project");
		return new JdtFinder().findProject(projectName);
	}

	public IJavaElement retrieveTarget(IJavaProject project) throws JavaModelException {
		String targetRef = readRequiredStringParam("target");
		if (targetRef.contains("#")) {
			return new JdtFinder().retreiveMethod(project, targetRef);
		}
		return new JdtFinder().retreiveType(project, targetRef);
	}

	public IType retrieveTestClass(IJavaProject project) throws JavaModelException {
		String testClass = readStringParam("testClass", null);
		if (testClass != null) {
			return new JdtFinder().retreiveType(project, testClass);
		}
		return null;
	}

	public IFile readFilePath() {
		return readFilePath("filePath");
	}

	public IFolder readFolderPath(String parameter) {
		IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
		return root.getFolder(new Path(readRequiredValuedStringParam(parameter)));
	}

	public IResource readSourcePath() {
		IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
		Path sourcePath = new Path(readRequiredValuedStringParam("sourcePath"));
		IResource source = root.findMember(sourcePath);
		if (source == null) {
			throw new ToolExecutionException("Source [" + sourcePath.toString() + "] does not exist.");
		}
		return source;
	}

	public IResource readTargetPath() {
		IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
		Path targetPath = new Path(
				new ParameterReader(Tool.MoveFile, parameters).readRequiredValuedStringParam("targetPath"));
		IResource target = root.findMember(targetPath);
		if (target != null) {
			throw new ToolExecutionException("Source [" + target.toString() + "] does not exist.");
		}
		return target;
	}

	public IResource readRessourcePath(String parameter) {
		String path = readRequiredValuedStringParam(parameter);
		IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
		IResource resource = root.findMember(new Path(path));
		if (resource == null) {
			throw new ToolExecutionException("Resource not found: " + path);
		}
		return resource;
	}

	private IFile readFilePath(String parameter) {
		IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
		return root.getFile(new Path(readRequiredValuedStringParam(parameter)));
	}

	public IFile readPlanPath() {
		IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
		String planName = readRequiredValuedStringParam("name");
		planName = planName.trim().toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-+|-+$)", "");
		String path = "/" + Context.getInstance().getProjectName() + "/plans/" + planName + ".md";
		return root.getFile(new Path(path));
	}


	public String readRequiredStringParam(String parameter) {
		String value = (String) parameters.get(parameter);
		if (value == null) {
			throw new MissingArgumentToolExecutionException(parameter, tool, rootParameters);
		}
		return value;
	}

	public String readRequiredValuedStringParam(String parameter) {
		String value = readRequiredStringParam(parameter);
		if (value.isEmpty()) {
			throw new MissingValueArgumentToolExecutionException(parameter, tool, rootParameters);
		}
		return value;
	}

	public String readStringParam(String parameter, String defolt) {
		return (String) parameters.getOrDefault(parameter, defolt);
	}

	public int readIntParam(String parameter, int defolt) {
		return (int) (double) parameters.getOrDefault(parameter, (double) defolt);
	}

	@SuppressWarnings("unchecked")
	public List<SearchReplace> readEdits() {
		List<Map<String, Object>> edits = (List<Map<String, Object>>) parameters.get("edits");
		List<SearchReplace> results = new ArrayList<>();
		for (Map<String, Object> edit : edits) {
			String search = new ParameterReader(tool, edit, parameters).readRequiredValuedStringParam("oldText");
			String replace = new ParameterReader(tool, edit, parameters).readRequiredStringParam("newText");
			results.add(new SearchReplace(search, replace));
		}
		return results;
	}

}
