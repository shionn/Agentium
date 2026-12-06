package agentium.core.tool;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;

public class ReadFileTool implements ITool {

	public String doTooling() {
		IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();

		return "";
	}

	@Override
	public String getName() {
		return "readFile";
	}

	@Override
	public String getDescription() {
		return "Read a file from the Eclipse workspace.";
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<String, Parameter>();
		parameters
				.put("filePath",
						Parameter
								.builder()
								.string()
								.description("workspace-relative path (ex: /Project/subfolder/filename.ext)")
								.build());
		parameters
				.put("startLine",
						Parameter.builder().integer().description("first line, 0-based; 0 = first line").build());
		parameters
				.put("endLine",
						Parameter.builder().integer().description("last line, 0-based; -1 = end file").build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("filePath");
	}
}
