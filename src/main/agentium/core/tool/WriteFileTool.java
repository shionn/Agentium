package agentium.core.tool;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;

import agentium.core.mode.Mode;
import agentium.core.model.request.Tool.Function.Parameters.Parameter;
import agentium.core.tool.file.FileWriter;
import agentium.core.tool.parameter.ParameterReader;

public class WriteFileTool implements ITool {

	private static final String DESCRIPTION = "Write content to a file in the workspace. "
			+ "Creates parent directories if needed and overwrites the file if it already exists. "
			+ "Use EditFile to modify an existing file without rewriting it entirely.";
	private static final String FILE_PATH_DESCRIPTION = "workspace-relative path of the file (ex: /Project/subfolder/filename.ext)";

	@Override
	public String doTooling(Map<String, Object> parameters) throws Exception {
		IFile file = new ParameterReader(Tool.WriteFile, parameters).readFilePath();
		String content = new ParameterReader(Tool.WriteFile, parameters).readRequiredStringParam("content");
		new FileWriter().write(file, content);
		return "File " + file.getFullPath().toString() + " written.";
	}

	@Override
	public String getDescription() {
		return DESCRIPTION;
	}

	@Override
	public Map<String, Parameter> getParameters() {
		Map<String, Parameter> parameters = new HashMap<String, Parameter>();
		parameters.put("filePath", Parameter.builder().string().description(FILE_PATH_DESCRIPTION).build());
		parameters
				.put("content", Parameter.builder().string().description("full content to write to the file").build());
		return parameters;
	}

	@Override
	public List<String> getRequiredParameters() {
		return Arrays.asList("filePath", "content");
	}

	@Override
	public List<Mode> getModes() {
		return Arrays.asList(Mode.Agent);
	}

}
