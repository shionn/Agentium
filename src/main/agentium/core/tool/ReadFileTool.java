package agentium.core.tool;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IWorkspaceRoot;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.Path;

import com.google.gson.Gson;

import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.model.response.sse.Sse.Choice.Delta.ToolCall;

public class ReadFileTool implements ITool {

	@Override
	public String doTooling(ToolCall call) throws Exception {
		@SuppressWarnings("unchecked")
		Map<String, Object> parameters = new Gson().fromJson(call.getFunction().getArguments(), HashMap.class);
		String filePath = (String) parameters.get("filePath");
		int start = (int) parameters.getOrDefault("startLine", 0);
		int end = (int) parameters.getOrDefault("endLine", -1);
			
		IWorkspaceRoot root = ResourcesPlugin.getWorkspace().getRoot();
		
		IFile file = root.getFile(new Path(filePath));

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
