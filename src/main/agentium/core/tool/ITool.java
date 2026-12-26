package agentium.core.tool;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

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

	default List<Mode> getModes() {
		return Arrays.asList(Mode.values());
	}

}
