package agentium.core.tool;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.Path;

import agentium.core.mode.Mode;
import agentium.core.model.request.Tool.Function.Parameters.Parameter;

public interface ITool {

	static final String PATH_DESCRIPTION = "workspace-relative path to search in. `/`=in all workspace, `/Project/`=in project, `/Project/subfolder/`=in project subfolder";

	String doTooling(Map<String, Object> parameters) throws Exception;

	default String getName() {
		return getClass().getSimpleName().replace("Tool", "");
	}

	String getDescription();

	Map<String, Parameter> getParameters();

	List<String> getRequiredParameters();

	default IResource pathToRessource(String path) {
		IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
		IResource folder = null;
		if ("/".equals(path)) {
			folder = root;
		} else {
			try {
				folder = root.getProject(path.replaceAll("/", ""));
			} catch (RuntimeException e) {
				folder = root.getFolder(new Path(path));
			}
		}
		return folder;
	}

	default String readRequiredStringParam(Map<String, Object> parameters, String parameter) {
		String value = (String) parameters.get(parameter);
		if (value == null) {
			throw new IllegalArgumentException(parameter + " is required");
		}
		return value;
	}

	default List<Mode> getModes() {
		return Arrays.asList(Mode.values());
	}

}
