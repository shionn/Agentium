package agentium.core.tool;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import agentium.core.mode.Mode;
import agentium.core.model.request.Tool.Function.Parameters.Parameter;

public interface ITool {

//	static final String PATH_DESCRIPTION = "workspace-relative path to search in. `/`=in all workspace, `/Project/`=in the project, `/Project/subfolder/`=in project subfolder";
//	static final String FILE_PATH_DESCRIPTION = "workspace-relative path of the file (ex: /Project/subfolder/filename.ext)";
//	static final String RESOURCE_PATH_DESCRIPTION = "workspace-relative path of the file or folder (ex: /Project/subfolder/name)";

	String doTooling(Map<String, Object> parameters) throws Exception;

	default String getName() {
		return getClass().getSimpleName().replace("Tool", "");
	}

	String getDescription();

	Map<String, Parameter> getParameters();

	List<String> getRequiredParameters();

	default List<Mode> getModes() {
		return Arrays.asList(Mode.values());
	}

}
